package com.ducvm.mayday.dataset.medical_record;

import java.util.List;
import java.util.Map;

public record MedicalRecordAnswerSection(
		String section,
		List<Map<String, Object>> values
) {}
