package com.ducvm.mayday.service;

import com.ducvm.mayday.dataset.*;
import com.google.api.core.ApiFuture;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.*;
import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessagingException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ExecutionException;

@Service
public class NotificationService {

	private static final String TOKEN_COLLECTION = "user_fcm_tokens";
	private static final String NOTIFICATION_COLLECTION = "notifications";

	private final Firestore firestore;
	private final FcmService fcmService;

	public NotificationService(
			Firestore firestore,
			FcmService fcmService
	) {
		this.firestore = firestore;
		this.fcmService = fcmService;
	}

	// --------------------------------------------------
	// TOKEN01: REGISTER FCM TOKEN
	// --------------------------------------------------

	public FcmTokenResponse registerFcmToken(
			Long accountId,
			RegisterFcmTokenRequest request
	) {
		if (request == null
				|| request.fcmToken() == null
				|| request.fcmToken().isBlank()) {
			throw new IllegalArgumentException("FCM token is required");
		}

		if (request.deviceType() == null
				|| request.deviceType().isBlank()) {
			throw new IllegalArgumentException("Device type is required");
		}

		String userId = accountId.toString();
		String documentId = hashToken(request.fcmToken());

		DocumentReference document = firestore
				.collection(TOKEN_COLLECTION)
				.document(documentId);

		DocumentSnapshot existing = get(document.get());

		Instant now = Instant.now();

		Map<String, Object> data = new HashMap<>();

		data.put("user_id", userId);
		data.put("fcm_token", request.fcmToken());
		data.put("device_type", request.deviceType());
		data.put("updated_at", Timestamp.now());

		if (!existing.exists()) {
			data.put("created_at", Timestamp.now());
		}

		set(document, data);

		return new FcmTokenResponse(
				documentId,
				userId,
				request.fcmToken(),
				request.deviceType(),
				existing.exists()
						? toIsoString(existing.getTimestamp("created_at"))
						: now.toString(),
				now.toString()
		);
	}

	// --------------------------------------------------
	// NOTIF01: GET NOTIFICATIONS
	// --------------------------------------------------

	public List<NotificationResponse> getNotifications(
			Long accountId,
			int page,
			int limit
	) {
		if (page < 1 || limit < 1) {
			throw new IllegalArgumentException(
					"Page and limit must be positive"
			);
		}

		Query query = firestore
				.collection(NOTIFICATION_COLLECTION)
				.whereEqualTo("user_id", accountId.toString())
				.orderBy("created_at", Query.Direction.DESCENDING)
				.offset((page - 1) * limit)
				.limit(limit);

		QuerySnapshot snapshot = get(query.get());

		List<NotificationResponse> notifications = new ArrayList<>();

		for (DocumentSnapshot document : snapshot.getDocuments()) {
			notifications.add(toNotificationResponse(document));
		}

		return notifications;
	}

	// --------------------------------------------------
	// NOTIF02: MARK NOTIFICATION AS READ
	// --------------------------------------------------

	public NotificationResponse markAsRead(
			Long accountId,
			String notificationId
	) {
		DocumentReference document = firestore
				.collection(NOTIFICATION_COLLECTION)
				.document(notificationId);

		DocumentSnapshot snapshot = get(document.get());

		if (!snapshot.exists()) {
			throw new NoSuchElementException(
					"Notification does not exist"
			);
		}

		verifyOwnership(snapshot, accountId);

		update(document, Map.of(
				"is_read", "1",
				"updated_at", Timestamp.now()
		));

		DocumentSnapshot updatedSnapshot = get(document.get());

		return toNotificationResponse(updatedSnapshot);
	}

	// --------------------------------------------------
	// NOTIF04: DELETE NOTIFICATION
	// --------------------------------------------------

	public void deleteNotification(
			Long accountId,
			String notificationId
	) {
		DocumentReference document = firestore
				.collection(NOTIFICATION_COLLECTION)
				.document(notificationId);

		DocumentSnapshot snapshot = get(document.get());

		if (!snapshot.exists()) {
			throw new NoSuchElementException(
					"Notification does not exist"
			);
		}

		verifyOwnership(snapshot, accountId);

		delete(document);
	}

	// --------------------------------------------------
	// SEND NOTIFICATION
	// --------------------------------------------------

	public NotificationResponse sendNotification(
			Long accountId,
			String title,
			String body,
			String type,
			String avatar,
			String referenceId
	) throws FirebaseMessagingException {

		String userId = accountId.toString();

		// Save notification history first.
		DocumentReference notificationDocument = firestore
				.collection(NOTIFICATION_COLLECTION)
				.document();

		Timestamp now = Timestamp.now();

		Map<String, Object> notificationData = new HashMap<>();

		notificationData.put("user_id", userId);
		notificationData.put("title", title);
		notificationData.put("body", body);
		notificationData.put("type", type);
		notificationData.put("is_read", "0");
		notificationData.put("created_at", now);
		notificationData.put("updated_at", now);

		if (avatar != null) {
			notificationData.put("avatar", avatar);
		}

		if (referenceId != null) {
			notificationData.put("reference_id", referenceId);
		}

		set(notificationDocument, notificationData);

		// Retrieve all registered devices belonging to this account.
		Query tokenQuery = firestore
				.collection(TOKEN_COLLECTION)
				.whereEqualTo("user_id", userId);

		QuerySnapshot tokenSnapshot = get(tokenQuery.get());

		List<String> tokens = new ArrayList<>();

		for (DocumentSnapshot tokenDocument
				: tokenSnapshot.getDocuments()) {

			String token = tokenDocument.getString("fcm_token");

			if (token != null && !token.isBlank()) {
				tokens.add(token);
			}
		}

		// Send to devices in batches of at most 500.
		for (int i = 0; i < tokens.size(); i += 500) {
			List<String> batch = tokens.subList(
					i,
					Math.min(i + 500, tokens.size())
			);

			Map<String, String> fcmData = new HashMap<>();
			fcmData.put("notification_id", notificationDocument.getId());
			fcmData.put("type", type);

			if (referenceId != null) {
				fcmData.put("reference_id", referenceId);
			}

			BatchResponse response = fcmService.sendToDevices(
					batch,
					title,
					body,
					fcmData
			);

			// The response can be inspected to handle invalid tokens.
		}

		return toNotificationResponse(
				get(notificationDocument.get())
		);
	}

	// --------------------------------------------------
	// FIRESTORE HELPERS
	// --------------------------------------------------

	private void verifyOwnership(
			DocumentSnapshot document,
			Long accountId
	) {
		String ownerId = document.getString("user_id");

		if (!Objects.equals(ownerId, accountId.toString())) {
			throw new SecurityException(
					"You do not have access to this notification"
			);
		}
	}

	private NotificationResponse toNotificationResponse(
			DocumentSnapshot document
	) {
		return new NotificationResponse(
				document.getId(),
				document.getString("user_id"),
				document.getString("title"),
				document.getString("body"),
				document.getString("type"),
				document.getString("avatar"),
				document.getString("reference_id"),
				document.getString("is_read"),
				toIsoString(document.getTimestamp("created_at")),
				toIsoString(document.getTimestamp("updated_at"))
		);
	}

	private String toIsoString(Timestamp timestamp) {
		return timestamp == null
				? null
				: timestamp.toDate().toInstant().toString();
	}

	private String hashToken(String token) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");

			byte[] hash = digest.digest(
					token.getBytes(StandardCharsets.UTF_8)
			);

			return HexFormat.of().formatHex(hash);

		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(
					"SHA-256 is not available",
					e
			);
		}
	}

	private <T> T get(ApiFuture<T> future) {
		try {
			return future.get();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(
					"Firestore operation was interrupted",
					e
			);
		} catch (ExecutionException e) {
			throw new IllegalStateException(
					"Firestore operation failed",
					e.getCause()
			);
		}
	}

	private void set(
			DocumentReference document,
			Map<String, Object> data
	) {
		get(document.set(data));
	}

	private void update(
			DocumentReference document,
			Map<String, Object> data
	) {
		get(document.update(data));
	}

	private void delete(DocumentReference document) {
		get(document.delete());
	}
}

