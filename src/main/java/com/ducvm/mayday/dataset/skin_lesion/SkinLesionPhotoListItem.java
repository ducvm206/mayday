package com.ducvm.mayday.dataset.skin_lesion;

import com.ducvm.mayday.dataset.AttachmentInfoResponse;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;

public record SkinLesionPhotoListItem(
		@JsonProperty("photo_id")
		String photoId,

		@JsonProperty("episode_id")
		String episodeId,

		@JsonProperty("location_id")
		String locationId,

		@JsonProperty("attachment_id")
		String attachmentId,

		@JsonProperty("taken_at")
		Instant takenAt,

		@JsonProperty("milestone")
		String milestone,

		@JsonProperty("itch_score")
		Short itchScore,

		@JsonProperty("pain_score")
		Short painScore,

		@JsonProperty("burn_score")
		Short burnScore,

		@JsonProperty("hives_count")
		Integer hivesCount,

		@JsonProperty("local_auas")
		BigDecimal localAuas,

		@JsonProperty("annotated_url")
		String annotatedUrl,

		@JsonProperty("created_at")
		Instant createdAt,

		@JsonProperty("updated_at")
		Instant updatedAt,

		@JsonProperty("attachment")
		AttachmentInfoResponse attachment
) {}
