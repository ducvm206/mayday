package com.ducvm.mayday.dataset.medical_record;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ClassificationOptionResponse(
		Integer id,

		@JsonProperty("option_text")
		String optionText,

		@JsonProperty("option_value")
		String optionValue
) {}
