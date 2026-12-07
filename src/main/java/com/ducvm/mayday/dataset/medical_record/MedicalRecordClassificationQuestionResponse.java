package com.ducvm.mayday.dataset.medical_record;

import java.util.List;

public record MedicalRecordClassificationQuestionResponse(
		String questionId,
		String question,
		String type,
		List<String> options
) {
}
