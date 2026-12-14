package com.ducvm.mayday.dataset.medical_record;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

public record CreateMedicalRecordRequest(
		@JsonProperty("patient_id") @JsonAlias("patientId") Long patientId,
		@JsonProperty("template_id") @JsonAlias("templateId") JsonNode templateId,
		@JsonProperty("record_type") @JsonAlias("recordType") String recordType,
		List<Answer> answers
) {
	public record Answer(
			@JsonProperty("question_id") @JsonAlias("questionId") Long questionId,
			@JsonProperty("question_option_id") @JsonAlias("questionOptionId") Long questionOptionId,
			@JsonProperty("answer_text") @JsonAlias("answerText") String answerText,
			@JsonProperty("answer_value") @JsonAlias("answerValue") JsonNode answerValue
	) {}
}
