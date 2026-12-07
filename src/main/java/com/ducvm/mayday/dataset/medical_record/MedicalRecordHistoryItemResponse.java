package com.ducvm.mayday.dataset.medical_record;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record MedicalRecordHistoryItemResponse(
		@JsonProperty("medical_record_id")
		Long medicalRecordId,

		String status,

		String instructions,

		@JsonProperty("first_visit_time")
		Instant firstVisitTime
) {}
