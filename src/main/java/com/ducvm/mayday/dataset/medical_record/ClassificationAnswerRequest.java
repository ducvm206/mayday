package com.ducvm.mayday.dataset.medical_record;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record ClassificationAnswerRequest(
		@JsonProperty("question_id")
		@NotBlank String questionId,

		@JsonProperty("option_value")
		@NotBlank String optionValue
) {}
