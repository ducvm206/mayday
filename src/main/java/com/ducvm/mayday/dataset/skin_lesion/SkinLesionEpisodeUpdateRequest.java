package com.ducvm.mayday.dataset.skin_lesion;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SkinLesionEpisodeUpdateRequest(
		@JsonProperty("name")
		String name,

		@JsonProperty("occurred_at")
		String occurredAt,

		@JsonProperty("context_tags")
		String contextTags,

		@JsonProperty("context_other")
		String contextOther,

		@JsonProperty("description")
		String description,

		@JsonProperty("medication_name")
		String medicationName,

		@JsonProperty("medication_taken_ago")
		String medicationTakenAgo,

		@JsonProperty("medication_unit")
		String medicationUnit
) {}
