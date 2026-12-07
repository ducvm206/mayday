package com.ducvm.mayday.dataset.medical_record;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UpdateMedicalRecordStatusResponse(
		@JsonProperty("medical_record_id")
		Long medicalRecordId,

		@JsonProperty("patient_id")
		Long patientId,

		@JsonProperty("assigned_doctor_id")
		Long assignedDoctorId,

		@JsonProperty("created_by")
		Long createdBy,

		@JsonProperty("template_id")
		String templateId,

		String status,

		String instructions,

		@JsonProperty("completed_at")
		String completedAt,

		@JsonProperty("updated_at")
		String updatedAt
) {}
