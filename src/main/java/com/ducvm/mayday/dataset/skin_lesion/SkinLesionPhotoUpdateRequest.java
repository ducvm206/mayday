package com.ducvm.mayday.dataset.skin_lesion;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

public record SkinLesionPhotoUpdateRequest(
		@JsonProperty("milestone")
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
