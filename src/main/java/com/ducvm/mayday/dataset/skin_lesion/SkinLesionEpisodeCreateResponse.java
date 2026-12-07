package com.ducvm.mayday.dataset.skin_lesion;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record SkinLesionEpisodeCreateResponse(

		@JsonProperty("episode_id")
		String episodeId,

		@JsonProperty("medical_record_id")
		String medicalRecordId,

		@JsonProperty("patient_id")
		String patientId,

		@JsonProperty("name")
		String name,

		@JsonProperty("occurred_at")
		Instant occurredAt,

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
		String description,

		@JsonProperty("created_at")
		Instant createdAt,

		@JsonProperty("updated_at")
		Instant updatedAt
) {}
