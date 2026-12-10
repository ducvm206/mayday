
package com.ducvm.mayday.service;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class FcmService {

	private final FirebaseMessaging firebaseMessaging;

	public FcmService() {
		this.firebaseMessaging = FirebaseMessaging.getInstance();
	}

	/**
	 * Send a push notification to one device.
	 *
	 * @param fcmToken   recipient device's FCM token
	 * @param title      notification title
	 * @param body       notification content
	 * @param data       additional key-value data
	 * @return Firebase message ID
	 */
	public String sendToDevice(
			String fcmToken,
			String title,
			String body,
			Map<String, String> data
	) throws FirebaseMessagingException {

		Message.Builder messageBuilder = Message.builder()
				.setToken(fcmToken)
				.setNotification(
						Notification.builder()
								.setTitle(title)
								.setBody(body)
								.build()
				);

		if (data != null && !data.isEmpty()) {
			messageBuilder.putAllData(data);
		}

		return firebaseMessaging.send(messageBuilder.build());
	}

	/**
	 * Send a push notification to multiple devices.
	 *
	 * @param fcmTokens recipient device tokens
	 * @param title     notification title
	 * @param body      notification content
	 * @param data      additional key-value data
	 * @return Firebase batch response
	 */
	public com.google.firebase.messaging.BatchResponse sendToDevices(
			java.util.List<String> fcmTokens,
			String title,
			String body,
			Map<String, String> data
	) throws FirebaseMessagingException {

		if (fcmTokens == null || fcmTokens.isEmpty()) {
			throw new IllegalArgumentException("FCM token list cannot be empty");
		}

		var message = com.google.firebase.messaging.MulticastMessage.builder()
				.addAllTokens(fcmTokens)
				.setNotification(
						Notification.builder()
								.setTitle(title)
								.setBody(body)
								.build()
				);

		if (data != null && !data.isEmpty()) {
			message.putAllData(data);
		}

		return firebaseMessaging.sendEachForMulticast(message.build());
	}
}

