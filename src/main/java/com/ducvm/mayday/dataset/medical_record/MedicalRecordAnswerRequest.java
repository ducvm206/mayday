package com.ducvm.mayday.dataset.medical_record;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;

public record MedicalRecordAnswerRequest(
		@JsonProperty("question_id")
		@NotBlank String questionId,

		@JsonProperty("question_option_id")
		Integer questionOptionId,

		@JsonProperty("answer_text")
		String answerText,

		@JsonProperty("answer_value")
		JsonNode answerValue
) {}
