package com.ducvm.mayday.dataset.medical_record;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AcceptMedicalRecordResponse(
		@JsonProperty("medical_record_id")
		Long medicalRecordId,

		@JsonProperty("assigned_doctor_id")
		Long assignedDoctorId,

		String status
) {}