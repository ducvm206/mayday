package com.ducvm.mayday.dataset;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ClassifyMedicalRecordRequest(
		@NotEmpty
		List<ClassificationAnswerRequest> answers
) {}
