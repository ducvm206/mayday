package com.ducvm.mayday.service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.ducvm.mayday.util.Constant;

@Service
public class OtpService {

	private static final Duration TTL =
			Duration.ofSeconds(Constant.OTP_EXPIRY_SECONDS);

	private final Clock clock;

	private final Map<String, OtpEntry> store =
			new ConcurrentHashMap<>();

	private final SecureRandom random = new SecureRandom();

	private final String testOtpCode;

	private final AtomicInteger testSequence =
			new AtomicInteger(123450);

	private static class OtpEntry {

		private final String code;
		private final Instant issuedAt;
		private final Instant expiresAt;

		private OtpEntry(
				String code,
				Instant issuedAt,
				Instant expiresAt) {

			this.code = code;
			this.issuedAt = issuedAt;
			this.expiresAt = expiresAt;
		}

		public String getCode() {
			return code;
		}

		public Instant getExpiresAt() {
			return expiresAt;
		}
	}

	public OtpService(
			Clock clock,
			@Value("${app.otp.test-code:}") String testOtpCode) {

		this.clock = clock;
		this.testOtpCode = testOtpCode;
	}

	/**
	 * Generate and store a new OTP.
	 * A newly generated OTP replaces the previous one.
	 */
	public synchronized String generate(String phone) {

		Instant now = clock.instant();

		String code = generateCode();

		OtpEntry entry = new OtpEntry(
				code,
				now,
				now.plus(TTL)
		);

		store.put(phone, entry);

		return code;
	}

	/**
	 * Verify and consume an OTP.
	 *
	 * Incorrect OTPs do not invalidate the stored OTP.
	 */
	public synchronized boolean verifyAndConsume(
			String phone,
			String code) {

		OtpEntry entry = store.get(phone);

		if (entry == null) {
			return false;
		}

		Instant now = clock.instant();

		if (!entry.getExpiresAt().isAfter(now)) {
			store.remove(phone, entry);
			return false;
		}

		if (code == null || !entry.getCode().equals(code)) {
			return false;
		}

		store.remove(phone, entry);

		return true;
	}

	/**
	 * Check whether an OTP is valid without consuming it.
	 */
	public boolean isValid(String phone, String code) {

		OtpEntry entry = store.get(phone);

		if (entry == null) {
			return false;
		}

		if (!entry.getExpiresAt().isAfter(clock.instant())) {
			store.remove(phone, entry);
			return false;
		}

		return code != null && entry.getCode().equals(code);
	}

	/**
	 * Manually invalidate an OTP.
	 */
	public void invalidate(String phone) {
		store.remove(phone);
	}

	/**
	 * Retrieve an OTP for the protected test adapter only.
	 */
	public String getOtp(String phone) {

		OtpEntry entry = store.get(phone);

		if (entry == null) {
			return null;
		}

		if (!entry.getExpiresAt().isAfter(clock.instant())) {
			store.remove(phone, entry);
			return null;
		}

		return entry.getCode();
	}

	/**
	 * Generate a six-digit OTP.
	 */
	private String generateCode() {

		if (testOtpCode == null || testOtpCode.isBlank()) {
			return String.format(
					"%06d",
					random.nextInt(1_000_000)
			);
		}

		return String.format(
				"%06d",
				testSequence.getAndIncrement() % 1_000_000
		);
	}

	/**
	 * Remove expired OTP entries.
	 */
	public synchronized void purgeExpired() {

		Instant now = clock.instant();

		store.entrySet().removeIf(
				entry -> !entry.getValue()
						.getExpiresAt()
						.isAfter(now)
		);
	}
}
