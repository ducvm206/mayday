package com.ducvm.mayday.dataset.medical_record;

public record UpdateMedicalRecordRequest(
		String status,
		String instructions
) {}
