package com.ducvm.mayday.dataset.skin_lesion;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record LesionLocationCreateRequest(
		@JsonProperty("episode_id")
		@NotNull
		Long episodeId,

		@JsonProperty("body_location")
		String bodyLocation,

		@JsonProperty("occurred_at")
		Instant occurredAt,

		@JsonProperty("related_medication")
		String relatedMedication,

		@JsonProperty("medication_time_before_onset")
		String medicationTimeBeforeOnset,

		@JsonProperty("onset_context")
		String onsetContext,

		@JsonProperty("other_onset_context")
		String otherOnsetContext,

		@JsonProperty("time_unit")
		String timeUnit
) {}
