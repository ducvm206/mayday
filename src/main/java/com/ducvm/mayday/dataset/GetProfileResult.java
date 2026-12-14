package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record GetProfileResult(
		@JsonProperty("user_id") Long userId,
		@JsonProperty("full_name") String fullName,
		String phone,
		@JsonProperty("role_id") Long roleId,
		String gender,
		@JsonProperty("year_of_birth") Integer yearOfBirth,
		String career,
		String ethnic,
		@JsonProperty("hamlet_address") String address,
		@JsonProperty("commune_address") String ward,
		@JsonProperty("city_address") String city,
		@JsonProperty("health_insurance_number") String healthInsuranceNumber,
		@JsonProperty("health_insurance_validate") String healthInsuranceValidate,
		@JsonProperty("next_of_kin_name") String nextOfKinName,
		@JsonProperty("next_of_kin_phone") String nextOfKinPhone,
		@JsonProperty("first_visit") LocalDate firstVisit,
		@JsonProperty("work_place") String workPlace
) {}
