package com.ducvm.mayday.dataset.medical_record;

import jakarta.validation.constraints.NotBlank;

public record UpdateMedicalRecordStatusRequest(
		@NotBlank
		String status,

		String instructions
) {}
