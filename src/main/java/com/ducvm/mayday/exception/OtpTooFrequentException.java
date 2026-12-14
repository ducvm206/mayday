package com.ducvm.mayday.exception;

public class OtpTooFrequentException extends RuntimeException {
	public OtpTooFrequentException() { super("OTP requested too frequently"); }
}
