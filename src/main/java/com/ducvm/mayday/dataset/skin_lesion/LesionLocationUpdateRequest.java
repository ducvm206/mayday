package com.ducvm.mayday.dataset.skin_lesion;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record LesionLocationUpdateRequest(
		@JsonProperty("body_part")
		@NotBlank
		String bodyPart,

		@JsonProperty("occurred_at")
		String occurredAt,

		@JsonProperty("context_tags")
		String contextTags,

		@JsonProperty("context_other")
		String contextOther,

		@JsonProperty("medication_name")
		String medicationName,

		@JsonProperty("medication_taken_at")
		String medicationTakenAt,

		@JsonProperty("medication_unit")
		String medicationUnit
) {}
