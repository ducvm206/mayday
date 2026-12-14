package com.ducvm.mayday.dataset.medical_record;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MedicalRecordCreatedResponse(
		@JsonProperty("medical_record_id")
		Long medicalRecordId,

		@JsonProperty("patient_id")
		Long patientId,

		@JsonProperty("record_type")
		String recordType,

		String status,
		@JsonProperty("template_id") String templateId,
		@JsonProperty("created_by") Long createdBy,
		@JsonProperty("assigned_doctor_id") Long assignedDoctorId,
		String instructions,
		@JsonProperty("created_at") java.time.Instant createdAt
) {}
