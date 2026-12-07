package com.ducvm.mayday.dataset.skin_lesion;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record SkinLesionEpisodeListItem(

		@JsonProperty("episode_id")
		String episodeId,

		@JsonProperty("medical_record")
		String medicalRecordId,

		@JsonProperty("patient_id")
		String patientId,

		@JsonProperty("name")
		String name,

		@JsonProperty("occurred_at")
		Instant occurredAt,

		@JsonProperty("description")
		String description,

		@JsonProperty("created_at")
		Instant createdAt,

		@JsonProperty("updated_at")
		Instant updatedAt

) {
}
