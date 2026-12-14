package com.ducvm.mayday.validator;

import com.ducvm.mayday.dataset.ChangePasswordRequest;
import com.ducvm.mayday.util.Constant;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;


@Component
public class ChangePasswordValidator {

	public Map<String, String> validate(ChangePasswordRequest req) {

		Map<String, String> errors = new LinkedHashMap<>();

		if (req == null) {
			errors.put("request", "Request body is required");
			return errors;
		}

		// Old password
		String oldPassword = req.getOldPassword();

		if (isMissing(oldPassword)) {
			errors.put("old_password", "Old password is required");
		} else if (oldPassword.isBlank()) {
			errors.put("old_password", "Old password must not be blank");
		}

		// New password
		String newPassword = req.getNewPassword();

		if (isMissing(newPassword)) {
			errors.put("new_password", "New password is required");
		} else if (newPassword.isBlank()) {
			errors.put("new_password", "New password must not be blank");
		} else if (newPassword.length() < Constant.PASSWORD_MIN_LENGTH
				|| newPassword.length() > Constant.PASSWORD_MAX_LENGTH) {
			errors.put("new_password",
					"New password must be "
							+ Constant.PASSWORD_MIN_LENGTH + "-"
							+ Constant.PASSWORD_MAX_LENGTH + " characters");
		}

		// Confirm password
		String confirmPassword = req.getConfirmPassword();

		if (isMissing(confirmPassword)) {
			errors.put("confirm_password", "Confirm password is required");
		} else if (confirmPassword.isBlank()) {
			errors.put("confirm_password", "Confirm password must not be blank");
		} else if (!errors.containsKey("new_password")
				&& !confirmPassword.equals(newPassword)) {
			errors.put("confirm_password",
					"Confirm password does not match new password");
		}

		return errors;
	}

	private boolean isMissing(String value) {
		return value == null || value.isEmpty();
	}
}

