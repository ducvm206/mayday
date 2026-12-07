package com.ducvm.mayday.dataset.medical_record;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ClassificationQuestionResponse(
		@JsonProperty("question_id")
		String questionId,

		@JsonProperty("question_text")
		String questionText,

		@JsonProperty("type_question")
		String typeQuestion,

		List<ClassificationOptionResponse> options
) {}
