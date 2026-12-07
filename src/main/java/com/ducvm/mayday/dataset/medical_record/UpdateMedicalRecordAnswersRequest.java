package com.ducvm.mayday.dataset.medical_record;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record UpdateMedicalRecordAnswersRequest(
		@NotEmpty
		List<MedicalRecordAnswerRequest> answers
) {}
