package com.ducvm.mayday.dataset;

import java.util.List;

public record MedicalRecordClassificationQuestionResponse(
		String questionId,
		String question,
		String type,
		List<String> options
) {
}
