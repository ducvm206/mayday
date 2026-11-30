package com.ducvm.mayday.dataset;

import jakarta.validation.constraints.NotBlank;

public record UpdateMedicalRecordStatusRequest(
		@NotBlank
		String status,

		String instructions
) {}
