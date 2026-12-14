package com.ducvm.mayday.dataset.medical_record;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record MedicalRecordResponse(
		@JsonProperty("medical_record_id")
		Long medicalRecordId,

		@JsonProperty("patient_id")
		Long patientId,

		@JsonProperty("record_type")
		String recordType,

		@JsonProperty("first_visit_time")
		Instant firstVisitTime,

		@JsonProperty("outpatient_treatment_start_date")
		LocalDate outpatientTreatmentStartDate,

		@JsonProperty("outpatient_treatment_end_date")
		LocalDate outpatientTreatmentEndDate,

		@JsonProperty("referral_diagnosis")
		String referralDiagnosis,

		@JsonProperty("initial_clinic_diagnosis")
		String initialClinicDiagnosis,

		@JsonProperty("insurance_treatment_outcome")
		String insuranceTreatmentOutcome,

		@JsonProperty("onset_duration_weeks")
		BigDecimal onsetDurationWeeks,

		String status,

		@JsonProperty("family_history_status")
		String familyHistoryStatus,

		@JsonProperty("family_history_details")
		String familyHistoryDetails,

		@JsonProperty("previously_treated")
		Boolean previouslyTreated,

		@JsonProperty("cancelled_by_person_id")
		Long cancelledByPersonId,

		@JsonProperty("cancelled_at")
		Instant cancelledAt,

		@JsonProperty("cancellation_reason")
		String cancellationReason,
		@JsonProperty("template_id") String templateId,
		@JsonProperty("created_by") Long createdBy,
		@JsonProperty("assigned_doctor_id") Long assignedDoctorId,
		String instructions,
		@JsonProperty("created_at") Instant createdAt,
		@JsonProperty("completed_at") Instant completedAt
) {}
