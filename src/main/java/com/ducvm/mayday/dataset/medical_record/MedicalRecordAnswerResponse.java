package com.ducvm.mayday.dataset.medical_record;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

public record MedicalRecordAnswerResponse(
		Long id,

		@JsonProperty("medical_record_id")
		Long medicalRecordId,

		@JsonProperty("question_id")
		String questionId,

		@JsonProperty("question_option_id")
		Integer questionOptionId,

		@JsonProperty("answer_text")
		String answerText,

		@JsonProperty("answer_value")
		JsonNode answerValue,

		@JsonProperty("answered_by")
		Long answeredBy,

		@JsonProperty("created_at")
		String createdAt,

		@JsonProperty("updated_at")
		String updatedAt
) {}
