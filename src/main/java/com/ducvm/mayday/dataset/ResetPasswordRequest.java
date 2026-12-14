package com.ducvm.mayday.dataset;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResetPasswordRequest {

	@JsonProperty("phone")
	private String phone;

	@JsonProperty("otp")
	private String otp;

	@JsonProperty("new_password")
	private String newPassword;
}
