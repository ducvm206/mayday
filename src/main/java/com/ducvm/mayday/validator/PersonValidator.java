package com.ducvm.mayday.validator;

import com.ducvm.mayday.dataset.PersonRequest;
import com.ducvm.mayday.enums.Sex;
import com.ducvm.mayday.util.Constant;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;


@Component
public class PersonValidator {

	private static final Set<String> ALLOWED_GENDERS =
			Set.of("male", "female", "other");

	public Map<String, String> validate(PersonRequest req) {

		Map<String, String> errors = new LinkedHashMap<>();

		if (req == null) {
			errors.put("request", "Request body is required");
			return errors;
		}

		// Full name
		String name = req.getFullName();

		if (isMissing(name)) {
			errors.put("full_name", "Full name is required");
		} else if (name.isBlank()) {
			errors.put("full_name", "Full name must not be blank");
		} else if (name.trim().length() > Constant.FULL_NAME_MAX_LENGTH) {
			errors.put("full_name",
					"Full name must not exceed "
							+ Constant.FULL_NAME_MAX_LENGTH + " characters");
		}

		// Phone
		String phone = req.getPhone();

		if (isMissing(phone)) {
			errors.put("phone", "Phone number is required");
		} else if (phone.isBlank()) {
			errors.put("phone", "Phone number must not be blank");
		} else if (!phone.trim().matches(Constant.PHONE_NUMBER_REGEX)) {
			errors.put("phone",
					"Phone number must be a valid Vietnamese mobile number");
		}

		// Password
		String password = req.getPassword();

		if (isMissing(password)) {
			errors.put("password", "Password is required");
		} else if (password.isBlank()) {
			errors.put("password", "Password must not be blank");
		} else if (password.length() < Constant.PASSWORD_MIN_LENGTH
				|| password.length() > Constant.PASSWORD_MAX_LENGTH) {
			errors.put("password",
					"Password must be "
							+ Constant.PASSWORD_MIN_LENGTH + "-"
							+ Constant.PASSWORD_MAX_LENGTH + " characters");
		}

		// Gender: optional, but exact API values only
		String gender = req.getGender();

		if (gender != null && !gender.isEmpty()
				&& !ALLOWED_GENDERS.contains(gender.trim().toLowerCase())) {
			errors.put("gender", "Gender must be 'male', 'female' or 'other'");
		}

		return errors;
	}

	private boolean isMissing(String value) {
		return value == null || value.isEmpty();
	}
}

