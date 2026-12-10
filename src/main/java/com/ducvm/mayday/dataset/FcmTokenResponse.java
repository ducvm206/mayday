package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;

public record FcmTokenResponse(
		String id,

		@JsonProperty("user_id")
		String userId,

		@JsonProperty("fcm_token")
		String fcmToken,

		@JsonProperty("device_type")
		String deviceType,

		@JsonProperty("created_at")
		String createdAt,

		@JsonProperty("updated_at")
		String updatedAt
) {}
