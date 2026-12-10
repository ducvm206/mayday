package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RegisterFcmTokenRequest(
		@JsonProperty("fcm_token")
		String fcmToken,

		@JsonProperty("device_type")
		String deviceType
) {}
