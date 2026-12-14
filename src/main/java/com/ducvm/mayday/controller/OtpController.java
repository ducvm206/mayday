package com.ducvm.mayday.controller;

import com.ducvm.mayday.config.MutableClock;
import com.ducvm.mayday.security.CustomUserDetailsService;
import com.ducvm.mayday.security.JwtService;
import com.ducvm.mayday.service.OtpService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Map;


@RestController
@RequestMapping("/api/test/otp")
@Slf4j
public class OtpController {

	private final OtpService otpService;
	private final MutableClock clock;
	private final CustomUserDetailsService userDetailsService;
	private final JwtService jwtService;
	private final String testHookToken;

	public OtpController(
			OtpService otpService,
			MutableClock clock,
			CustomUserDetailsService userDetailsService,
			JwtService jwtService,
			@Value("${app.test-hook.token:}") String testHookToken) {
		this.otpService = otpService;
		this.clock = clock;
		this.userDetailsService = userDetailsService;
		this.jwtService = jwtService;
		this.testHookToken = testHookToken;
	}

	private void validateToken(String token) {
		if (testHookToken.isBlank()
				|| token == null
				|| !MessageDigest.isEqual(
				testHookToken.getBytes(StandardCharsets.UTF_8),
				token.getBytes(StandardCharsets.UTF_8))) {
			log.warn("Test hook token validation failed");
			throw new ResponseStatusException(HttpStatus.FORBIDDEN);
		}
	}

	@GetMapping("/ping")
	public ResponseEntity<String> ping() {
		log.info("OTP TEST PING REACHED");
		return ResponseEntity.ok("OTP test controller is active");
	}

	@GetMapping("/token/expired")
	public ResponseEntity<?> expiredToken(
			@RequestParam String phone,
			@RequestHeader(value = "X-Test-Token", required = false)
			String token) {

		validateToken(token);
		return ResponseEntity.ok(Map.of(
				"token",
				jwtService.generateExpiredToken(
						userDetailsService.loadUserByUsername(phone)
				)
		));
	}

	@GetMapping
	public ResponseEntity<?> getOtp(
			@RequestParam String phone,
			@RequestHeader(value = "X-Test-Token", required = false)
			String token) {

		validateToken(token);

		String otp = otpService.getOtp(phone);

		if (otp == null) {
			return ResponseEntity.notFound().build();
		}

		return ResponseEntity.ok(Map.of("otp", otp));
	}

	@PostMapping("/clock/advance")
	public ResponseEntity<?> advanceClock(
			@RequestBody Map<String, Long> body,
			@RequestHeader(value = "X-Test-Token", required = false)
			String token) {

		validateToken(token);

		Long milliseconds = body.get("milliseconds");

		if (milliseconds == null || milliseconds < 0) {
			return ResponseEntity.badRequest().build();
		}

		clock.advance(Duration.ofMillis(milliseconds));

		return ResponseEntity.ok(Map.of("advanced", true));
	}

	@PostMapping("/clock/reset")
	public ResponseEntity<?> resetClock(
			@RequestHeader(value = "X-Test-Token", required = false)
			String token) {

		log.info("Reset endpoint reached");
		log.info("Received token length: {}",
				token == null ? -1 : token.length());

		validateToken(token);

		clock.reset();

		return ResponseEntity.ok(Map.of("reset", true));
	}
}

