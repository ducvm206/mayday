package com.ducvm.mayday.exception;

public class UserExistedException extends RuntimeException {
	public UserExistedException(String message) { super(message); }
}
