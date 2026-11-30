package com.ducvm.mayday.dataset;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record UpdateMedicalRecordAnswersRequest(
		@NotEmpty
		List<MedicalRecordAnswerRequest> answers
) {}
