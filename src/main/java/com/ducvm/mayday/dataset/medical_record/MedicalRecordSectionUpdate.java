package com.ducvm.mayday.dataset.medical_record;

import java.util.Map;

public record MedicalRecordSectionUpdate(
		String section,
		Map<String, Object> values
) {}
