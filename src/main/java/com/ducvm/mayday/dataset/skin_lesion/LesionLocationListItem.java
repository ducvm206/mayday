package com.ducvm.mayday.dataset.skin_lesion;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record LesionLocationListItem(
		@JsonProperty("location_id")
		String locationId,

		@JsonProperty("episode_id")
		String episodeId,

		@JsonProperty("body_part")
		String bodyPart,

		@JsonProperty("occurred_at")
		Instant occurredAt,

		@JsonProperty("context_tags")
		String contextTags,

		@JsonProperty("context_other")
		String contextOther,

		@JsonProperty("medication_name")
		String medicationName,

		@JsonProperty("medication_taken_at")
		String medicationTakenAt,

		@JsonProperty("medication_unit")
		String medicationUnit,

		@JsonProperty("created_at")
		Instant createdAt,

		@JsonProperty("updated_at")
		Instant updatedAt
) {}
