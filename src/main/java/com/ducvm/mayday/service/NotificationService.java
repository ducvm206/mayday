package com.ducvm.mayday.service;

import com.ducvm.mayday.dataset.FcmTokenResponse;
import com.ducvm.mayday.dataset.NotificationResponse;
import com.ducvm.mayday.dataset.RegisterFcmTokenRequest;
import com.ducvm.mayday.entity.Account;
import com.ducvm.mayday.entity.Notification;
import com.ducvm.mayday.entity.NotificationDevice;
import com.ducvm.mayday.entity.NotificationType;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.exception.ApiException;
import com.ducvm.mayday.repository.AccountRepository;
import com.ducvm.mayday.repository.NotificationDeviceRepository;
import com.ducvm.mayday.repository.NotificationRepository;
import com.ducvm.mayday.repository.NotificationTypeRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {
	private static final String FCM_PROVIDER = "FCM";

	private final NotificationRepository notificationRepository;
	private final NotificationTypeRepository notificationTypeRepository;
	private final NotificationDeviceRepository notificationDeviceRepository;
	private final AccountRepository accountRepository;
	private final EntityManager entityManager;
	private final ObjectMapper objectMapper;

	@Value("${notification.app-code:MAYDAY}")
	private String applicationCode;

	/** Store or refresh this account's FCM registration in the SQL device table. */
	public FcmTokenResponse registerFcmToken(Long accountId, RegisterFcmTokenRequest request) {
		if (request == null || request.fcmToken() == null || request.fcmToken().isBlank()) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}
	if (request.deviceType() == null || request.deviceType().isBlank()) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}
		if (request.fcmToken().length() > 1024) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);

		String platform = switch (request.deviceType().trim().toUpperCase()) {
			case "ANDROID" -> "ANDROID";
			case "IOS" -> "IOS";
			case "WEB" -> "WEB";
			default -> throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		};
		if (!accountRepository.existsById(accountId)) throw new ApiException(ResponseCode.OBJECT_NOT_EXISTED);

		Number generatedId = (Number) entityManager.createNativeQuery("""
				select public.fn_dang_ky_thiet_bi(
					:accountId, :applicationCode, :provider, :token,
					:platform, null, null
				)
				""")
				.setParameter("accountId", accountId)
				.setParameter("applicationCode", applicationCode)
				.setParameter("provider", FCM_PROVIDER)
				.setParameter("token", request.fcmToken().trim())
				.setParameter("platform", platform)
				.getSingleResult();
		NotificationDevice device = notificationDeviceRepository.findById(generatedId.longValue())
				.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
		return new FcmTokenResponse(
				device.getId().toString(), accountId.toString(), request.fcmToken().trim(),
				request.deviceType().trim().toLowerCase(), iso(device.getCreatedAt()), iso(device.getUpdatedAt()));
	}

	@Transactional(readOnly = true)
	public List<NotificationResponse> getNotifications(Long accountId, int page, int limit) {
		if (page < 1 || limit < 1 || limit > 100) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		Page<Notification> result = notificationRepository.findByAccount_IdAndDeletedAtIsNull(
				accountId, PageRequest.of(page - 1, limit, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"))));
		return result.getContent().stream().map(this::toResponse).toList();
	}

	public NotificationResponse markAsRead(Long accountId, String notificationId) {
		Notification notification = findNotification(notificationId);
		if (!notification.getAccount().getId().equals(accountId)) throw new ApiException(ResponseCode.NOT_ACCESS);
		if (notification.getDeletedAt() != null) throw new ApiException(ResponseCode.OBJECT_NOT_EXISTED);

		entityManager.createNativeQuery("select public.fn_danh_dau_da_doc(:notificationId, :accountId)")
				.setParameter("notificationId", notification.getId())
				.setParameter("accountId", accountId)
				.getSingleResult();
		entityManager.refresh(notification);
		return toResponse(notification);
	}

	public void deleteNotification(Long accountId, String notificationId) {
		Notification notification = findNotification(notificationId);
		if (!notification.getAccount().getId().equals(accountId)) throw new ApiException(ResponseCode.NOT_ACCESS);
		if (notification.getDeletedAt() != null) throw new ApiException(ResponseCode.OBJECT_NOT_EXISTED);
		entityManager.createNativeQuery("select public.fn_xoa_thong_bao(:notificationId, :accountId)")
				.setParameter("notificationId", notification.getId())
				.setParameter("accountId", accountId)
				.getSingleResult();
	}

	/** Persist an in-app notification. Push delivery is intentionally delegated to a non-Firebase provider. */
	public NotificationResponse createNotification(Long accountId, String title, String body, String type,
			String avatar, String referenceId) {
		Account account = accountRepository.findById(accountId)
				.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
		NotificationType notificationType = notificationTypeRepository.findById(type)
				.orElseThrow(() -> new ApiException(ResponseCode.PARAMETER_VALUE_INVALID));
		if (title == null || title.isBlank() || title.length() > 200) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);

		Notification notification = new Notification();
		notification.setAccount(account);
		notification.setType(notificationType);
		notification.setApplicationCode(applicationCode);
		notification.setTitle(title.trim());
		notification.setBody(body);
		if (avatar != null || referenceId != null) {
			ObjectNode data = objectMapper.createObjectNode();
			if (avatar != null) data.put("avatar", avatar);
			if (referenceId != null) data.put("reference_id", referenceId);
			notification.setData(data);
		}
		return toResponse(notificationRepository.saveAndFlush(notification));
	}

	private Notification findNotification(String rawId) {
		final Long id;
		try { id = Long.valueOf(rawId); }
		catch (RuntimeException ex) { throw new ApiException(ResponseCode.OBJECT_NOT_EXISTED); }
		return notificationRepository.findById(id)
				.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
	}

	private NotificationResponse toResponse(Notification notification) {
		JsonNode data = notification.getData();
		String avatar = data == null ? null : text(data.get("avatar"));
		String referenceId = data == null ? null : text(data.get("reference_id"));
		Instant created = notification.getCreatedAt();
		return new NotificationResponse(
				notification.getId().toString(), notification.getAccount().getId().toString(),
				notification.getTitle(), notification.getBody(), notification.getType().getCode(),
				avatar, referenceId, notification.getReadAt() == null ? "0" : "1",
				iso(created), iso(notification.getReadAt() == null ? created : notification.getReadAt()));
	}

	private String text(JsonNode value) { return value == null || value.isNull() ? null : value.asText(); }
	private String iso(Instant value) { return value == null ? null : value.toString(); }
}
