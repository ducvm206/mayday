package com.ducvm.mayday.exception;

import com.ducvm.mayday.enums.ResponseCode;
import org.springframework.security.core.AuthenticationException;

public class InvalidTokenException extends AuthenticationException {

	private final ResponseCode responseCode;

	public InvalidTokenException(ResponseCode responseCode) {
		super(responseCode.getMessageVi());
		this.responseCode = responseCode;
	}

	public ResponseCode getResponseCode() {
		return responseCode;
	}
}
