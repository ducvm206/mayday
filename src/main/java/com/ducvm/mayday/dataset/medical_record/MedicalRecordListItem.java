package com.ducvm.mayday.dataset.medical_record;


import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record MedicalRecordListItem(
		@JsonProperty("medical_record_id")
		Long medicalRecordId,

		@JsonProperty("patient_id")
		Long patientId,

		@JsonProperty("record_type")
		String recordType,

		String status,

		@JsonProperty("first_visit_time")
		Instant firstVisitTime
) {}

