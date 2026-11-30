package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record ClassificationAnswerRequest(
		@JsonProperty("question_id")
		@NotBlank String questionId,

		@JsonProperty("option_value")
		@NotBlank String optionValue
) {}
