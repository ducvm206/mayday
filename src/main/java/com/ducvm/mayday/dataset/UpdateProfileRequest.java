package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

/** Mutable request DTO so explicit JSON nulls can be distinguished from omitted fields. */
public class UpdateProfileRequest {
	private String fullName;
	private String gender;
	private String dateOfBirth;
	private String career;
	private String ethnic;
	private String hamletAddress;
	private String communeAddress;
	private String cityAddress;
	private String healthInsuranceNumber;
	private String healthInsuranceValidate;
	private String nextOfKinPhone;
	private String nextOfKinName;
	private String workPlace;
	private Integer yearOfBirth;
	private boolean careerPresent;
	private boolean nextOfKinNamePresent;
	private boolean workPlacePresent;

	@JsonProperty("full_name") public String fullName() { return fullName; }
	@JsonProperty("full_name") public void setFullName(String value) { fullName = value; }
	@JsonProperty("gender") public String gender() { return gender; }
	@JsonProperty("gender") public void setGender(String value) { gender = value; }
	@JsonProperty("date_of_birth") public String dateOfBirth() { return dateOfBirth; }
	@JsonProperty("date_of_birth") public void setDateOfBirth(String value) { dateOfBirth = value; }
	@JsonProperty("career") public String career() { return career; }
	@JsonProperty("career") public void setCareer(String value) { career = value; careerPresent = true; }
	@JsonProperty("ethnic") public String ethnic() { return ethnic; }
	@JsonProperty("ethnic") public void setEthnic(String value) { ethnic = value; }
	@JsonProperty("hamlet_address") public String hamletAddress() { return hamletAddress; }
	@JsonProperty("hamlet_address") public void setHamletAddress(String value) { hamletAddress = value; }
	@JsonProperty("commune_address") public String communeAddress() { return communeAddress; }
	@JsonProperty("commune_address") public void setCommuneAddress(String value) { communeAddress = value; }
	@JsonProperty("city_address") public String cityAddress() { return cityAddress; }
	@JsonProperty("city_address") public void setCityAddress(String value) { cityAddress = value; }
	@JsonProperty("health_insurance_number") public String healthInsuranceNumber() { return healthInsuranceNumber; }
	@JsonProperty("health_insurance_number") public void setHealthInsuranceNumber(String value) { healthInsuranceNumber = value; }
	@JsonProperty("health_insurance_validate") public String healthInsuranceValidate() { return healthInsuranceValidate; }
	@JsonProperty("health_insurance_validate") public void setHealthInsuranceValidate(String value) { healthInsuranceValidate = value; }
	@JsonProperty("next_of_kin_phone") public String nextOfKinPhone() { return nextOfKinPhone; }
	@JsonProperty("next_of_kin_phone") public void setNextOfKinPhone(String value) { nextOfKinPhone = value; }
	@JsonProperty("next_of_kin_name") public String nextOfKinName() { return nextOfKinName; }
	@JsonProperty("next_of_kin_name") public void setNextOfKinName(String value) { nextOfKinName = value; nextOfKinNamePresent = true; }
	@JsonProperty("work_place") public String workPlace() { return workPlace; }
	@JsonProperty("work_place") public void setWorkPlace(String value) { workPlace = value; workPlacePresent = true; }
	@JsonProperty("year_of_birth") public Integer yearOfBirth() { return yearOfBirth; }
	@JsonProperty("year_of_birth") @JsonDeserialize(using = StrictIntegerDeserializer.class)
	public void setYearOfBirth(Integer value) { yearOfBirth = value; }

	public boolean careerPresent() { return careerPresent; }
	public boolean nextOfKinNamePresent() { return nextOfKinNamePresent; }
	public boolean workPlacePresent() { return workPlacePresent; }
}
