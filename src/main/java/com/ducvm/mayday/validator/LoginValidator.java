package com.ducvm.mayday.validator;

import com.ducvm.mayday.dataset.LoginRequest;
import com.ducvm.mayday.util.Constant;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;


@Component
public class LoginValidator {

	public Map<String, String> validate(LoginRequest req) {

		Map<String, String> errors = new LinkedHashMap<>();

		if (req == null) {
			errors.put("request", "Request body is required");
			return errors;
		}

		// Phone number
		String phone = req.getPhone();

		if (isMissing(phone)) {
			errors.put("phoneNumber", "Phone number is required");
		} else if (phone.isBlank()) {
			errors.put("phoneNumber", "Phone number must not be blank");
		} else if (!phone.trim().matches(Constant.PHONE_NUMBER_REGEX)) {
			errors.put("phoneNumber",
					"Phone number must be a valid Vietnamese mobile number");
		}

		// Password
		String password = req.getPassword();

		if (isMissing(password)) {
			errors.put("password", "Password is required");
		} else if (password.isBlank()) {
			errors.put("password", "Password must not be blank");
		}

		return errors;
	}

	private boolean isMissing(String value) {
		return value == null || value.isEmpty();
	}
}
