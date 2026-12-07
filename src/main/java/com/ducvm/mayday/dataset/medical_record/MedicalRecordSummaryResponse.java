package com.ducvm.mayday.dataset.medical_record;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record MedicalRecordSummaryResponse(
		@JsonProperty("medical_record_id")
		Long medicalRecordId,

		String status,

		@JsonProperty("patient_name")
		String patientName,

		@JsonProperty("first_visit_time")
		Instant firstVisitTime
) {}
