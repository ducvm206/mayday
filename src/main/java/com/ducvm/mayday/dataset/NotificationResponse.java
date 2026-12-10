package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NotificationResponse(
		String id,

		@JsonProperty("user_id")
		String userId,

		String title,

		String body,

		String type,

		String avatar,

		@JsonProperty("reference_id")
		String referenceId,

		@JsonProperty("is_read")
		String isRead,

		@JsonProperty("created_at")
		String createdAt,

		@JsonProperty("updated_at")
		String updatedAt
) {}
