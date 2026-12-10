package com.ducvm.mayday.controller;

import com.ducvm.mayday.dataset.FcmTokenResponse;
import com.ducvm.mayday.dataset.NotificationResponse;
import com.ducvm.mayday.dataset.RegisterFcmTokenRequest;
import com.ducvm.mayday.entity.Account;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.exceptions.ApiException;
import com.ducvm.mayday.repository.AccountRepository;
import com.ducvm.mayday.security.JwtService;
import com.ducvm.mayday.service.NotificationService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/notifications")
public class NotificationController extends BaseController {

	private final NotificationService notificationService;
	private final JwtService jwtService;
	private final AccountRepository accountRepository;

	// =========================================================
	// Authentication helpers
	// =========================================================

	private String getToken(String authorization) {
		if (authorization == null
				|| !authorization.startsWith("Bearer ")) {
			throw new ApiException(ResponseCode.TOKEN_INVALID);
		}

		return authorization.substring(7);
	}

	private Account getAccount(String token) {
		String username = jwtService.extractUsername(token);

		return accountRepository.findByUsername(username)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);
	}

	private ResponseEntity<?> handleException(ApiException e) {
		if (e.getResponseCode() == ResponseCode.NOT_ACCESS) {
			return respond(
					HttpStatus.FORBIDDEN,
					ResponseCode.NOT_ACCESS,
					ResponseCode.NOT_ACCESS.getMessageVi(),
					null
			);
		}

		if (e.getResponseCode() == ResponseCode.TOKEN_INVALID) {
			return respond(
					HttpStatus.UNAUTHORIZED,
					ResponseCode.TOKEN_INVALID,
					ResponseCode.TOKEN_INVALID.getMessageVi(),
					null
			);
		}

		return handleApiException(e);
	}

	// =========================================================
	// POST /
	// token01: Register FCM device token
	// =========================================================

	@PostMapping
	public ResponseEntity<?> registerFcmToken(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@RequestBody(required = false)
			RegisterFcmTokenRequest request
	) {
		try {
			String token = getToken(authorization);
			Account account = getAccount(token);

			if (request == null
					|| request.fcmToken() == null
					|| request.fcmToken().isBlank()
					|| request.deviceType() == null
					|| request.deviceType().isBlank()) {
				throw new ApiException(
						ResponseCode.PARAMETER_NOT_ENOUGH
				);
			}

			FcmTokenResponse result =
					notificationService.registerFcmToken(
							account.getId(),
							request
					);

			return respond(
					HttpStatus.CREATED,
					ResponseCode.SUCCESS,
					"Đăng ký Token thành công",
					result
			);

		} catch (ApiException e) {
			return handleException(e);
		}
	}

	// =========================================================
	// GET /
	// notif01: Get notifications
	// =========================================================

	@GetMapping
	public ResponseEntity<?> getNotifications(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@RequestParam(defaultValue = "1")
			int page,

			@RequestParam(defaultValue = "20")
			int limit
	) {
		try {
			String token = getToken(authorization);
			Account account = getAccount(token);

			if (page < 1 || limit < 1) {
				throw new ApiException(
						ResponseCode.PARAMETER_VALUE_INVALID
				);
			}

			List<NotificationResponse> result =
					notificationService.getNotifications(
							account.getId(),
							page,
							limit
					);

			return respond(
					HttpStatus.OK,
					ResponseCode.SUCCESS,
					ResponseCode.SUCCESS.getMessageVi(),
					result
			);

		} catch (ApiException e) {
			return handleException(e);
		}
	}

	// =========================================================
	// PUT /{id}/read
	// notif02: Mark notification as read
	// =========================================================

	@PutMapping("/{id}/read")
	public ResponseEntity<?> markNotificationAsRead(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@PathVariable String id
	) {
		try {
			String token = getToken(authorization);
			Account account = getAccount(token);

			NotificationResponse result =
					notificationService.markAsRead(
							account.getId(),
							id
					);

			return respond(
					HttpStatus.OK,
					ResponseCode.SUCCESS,
					"Đã đánh dấu đọc",
					result
			);

		} catch (ApiException e) {
			return handleException(e);

		} catch (java.util.NoSuchElementException e) {
			return respond(
					HttpStatus.NOT_FOUND,
					ResponseCode.OBJECT_NOT_EXISTED,
					"Post is not existed",
					null
			);

		} catch (SecurityException e) {
			return respond(
					HttpStatus.FORBIDDEN,
					ResponseCode.NOT_ACCESS,
					ResponseCode.NOT_ACCESS.getMessageVi(),
					null
			);
		}
	}

	// =========================================================
	// DELETE /{id}
	// notif04: Delete notification
	// =========================================================

	@DeleteMapping("/{id}")
	public ResponseEntity<?> deleteNotification(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@PathVariable String id
	) {
		try {
			String token = getToken(authorization);
			Account account = getAccount(token);

			notificationService.deleteNotification(
					account.getId(),
					id
			);

			return respond(
					HttpStatus.OK,
					ResponseCode.SUCCESS,
					"Xóa thông báo thành công",
					Map.of()
			);

		} catch (ApiException e) {
			return handleException(e);

		} catch (java.util.NoSuchElementException e) {
			return respond(
					HttpStatus.NOT_FOUND,
					ResponseCode.OBJECT_NOT_EXISTED,
					"Post is not existed",
					null
			);

		} catch (SecurityException e) {
			return respond(
					HttpStatus.FORBIDDEN,
					ResponseCode.NOT_ACCESS,
					ResponseCode.NOT_ACCESS.getMessageVi(),
					null
			);
		}
	}
}

