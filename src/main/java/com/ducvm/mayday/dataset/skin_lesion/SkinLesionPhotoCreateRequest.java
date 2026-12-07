package com.ducvm.mayday.dataset.skin_lesion;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public record SkinLesionPhotoCreateRequest(
		@JsonProperty("episode_id")
		@NotNull
		Long episodeId,

		@JsonProperty("location_id")
		Long locationId,

		@JsonProperty("attachment_id")
		@NotNull
		Long attachmentId,

		@JsonProperty("taken_at")
		@NotNull
		Instant takenAt,

		@JsonProperty("milestone")
		@NotBlank
		String milestone,

		@JsonProperty("itch_score")
		@Min(0) @Max(10)
		Short itchScore,

		@JsonProperty("pain_score")
		@Min(0) @Max(10)
		Short painScore,

		@JsonProperty("burn_score")
		@Min(0) @Max(10)
		Short burnScore,

		@JsonProperty("hives_count")
		@Min(0)
		Integer hivesCount,

		@JsonProperty("local_auas")
		BigDecimal localAuas,

		@JsonProperty("annotated_url")
		String annotatedUrl
) {}
