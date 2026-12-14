package com.ducvm.mayday.util;

public class Constant {

	public static final String FULL_NAME_REGEX =
			"^[\\p{L}\\p{M}]+(?:[ '\\-][\\p{L}\\p{M}]+)*$";

	public static final int FULL_NAME_MAX_LENGTH = 63;

	public static final String PHONE_NUMBER_REGEX =
			"^(03|05|07|08|09)[0-9]{8}$";

	public static final long OTP_EXPIRY_SECONDS = 300;

	public static final long OTP_RESEND_COOLDOWN_SECONDS = 60;

	public static final int PASSWORD_MIN_LENGTH = 6;

	public static final int PASSWORD_MAX_LENGTH = 64;

}
