package com.ducvm.mayday.dataset.medical_record;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MedicalRecordListItemResponse(
		@JsonProperty("medical_record_id")
		Long medicalRecordId,

		@JsonProperty("patient_id")
		Long patientId,

		@JsonProperty("assigned_doctor_id")
		Long assignedDoctorId,

		@JsonProperty("template_id")
		String templateId,

		String status,

		@JsonProperty("created_at")
		String createdAt
) {}
