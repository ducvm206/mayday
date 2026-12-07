package com.ducvm.mayday.dataset.skin_lesion;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record SkinLesionEpisodeCreateRequest(

		@JsonProperty("medical_record_id")
		@NotBlank
		String medicalRecordId,

		@JsonProperty("name")
		@NotBlank
		String name,

		@JsonProperty("occurred_at")
		String occurredAt,

		@JsonProperty("context_tags")
		String contextTags,

		@JsonProperty("context_other")
		String contextOther,

		@JsonProperty("medication_name")
		String medicationName,

		@JsonProperty("medication_taken_ago")
		String medicationTakenAgo,

		@JsonProperty("medication_unit")
		String medicationUnit,

		@JsonProperty("description")
		String description
) {}
