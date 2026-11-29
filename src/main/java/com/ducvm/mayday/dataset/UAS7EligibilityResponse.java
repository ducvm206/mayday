package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UAS7EligibilityResponse(
		@JsonProperty("eligible")
		String eligible,

		@JsonProperty("medical_record_id")
		String medicalRecordId
) {}
