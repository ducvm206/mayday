package com.ducvm.mayday.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.Clock;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JwtService {

	@Value("${jwt.secret}")
	private String secret;

	@Value("${jwt.expiration}")
	private long expiration;

	@Autowired
	private Clock clock;

	/**
	 * Get the signing key.
	 */
	private SecretKey getSigningKey() {
		byte[] keyBytes = Decoders.BASE64.decode(secret);
		return Keys.hmacShaKeyFor(keyBytes);
	}

	/**
	 * Generate a JWT for an authenticated user.
	 */
	public String generateToken(UserDetails userDetails, Long sessionId) {
		Date now = Date.from(clock.instant());

		String username = userDetails.getUsername();
		String jti = UUID.randomUUID().toString();
		Instant expiresAt = now.toInstant().plusMillis(expiration);

		String token = Jwts.builder()
				.id(jti)
				.subject(username)
				.claim("sessionId", sessionId)
				.claim("roleId", ((CustomUserDetails) userDetails)
						.getAccount()
						.getRole()
						.getId())
				.issuedAt(now)
				.expiration(Date.from(expiresAt))
				.signWith(getSigningKey())
				.compact();

		return token;
	}

	/**
	 * Create a correctly signed but already-expired token for protected test hooks.
	 */
	public String generateExpiredToken(UserDetails userDetails) {
		Date expiresAt = new Date(System.currentTimeMillis() - 60_000);
		Date issuedAt = new Date(expiresAt.getTime() - 60_000);

		return Jwts.builder()
				.id(UUID.randomUUID().toString())
				.subject(userDetails.getUsername())
				.claim("roleId", ((CustomUserDetails) userDetails)
						.getAccount()
						.getRole()
						.getId())
				.issuedAt(issuedAt)
				.expiration(expiresAt)
				.signWith(getSigningKey())
				.compact();
	}

	/**
	 * Parse and verify a JWT, returning its claims.
	 * Throws a JwtException if the token is malformed, tampered with or expired.
	 */
	private Claims parseClaims(String token) {
		try {
			return Jwts.parser()
					.verifyWith(getSigningKey())
					.build()
					.parseSignedClaims(token)
					.getPayload();
		} catch (io.jsonwebtoken.JwtException | IllegalArgumentException ex) {
			throw new JwtException("Invalid or expired token", ex);
		}
	}

	private Claims extractAllClaims(String token) {
		return parseClaims(token);
	}

	/**
	 * Extract the phone number (subject) from a JWT.
	 */
	public String extractUsername(String token) {
		return extractAllClaims(token).getSubject();
	}

	/**
	 * Extract the Role ID from a JWT.
	 */
	public Long extractRoleId(String token) {
		return extractAllClaims(token).get("roleId", Long.class);
	}

	public Long extractSessionId(String token) {
		Object value = extractAllClaims(token).get("sessionId");
		if (!(value instanceof Number number) || number.longValue() <= 0) {
			throw new JwtException("Token has no valid login session");
		}
		return number.longValue();
	}

	/**
	 * Extract the JWT ID.
	 */
	public String extractJti(String token) {

		return extractAllClaims(token).getId();
	}

	/**
	 * Extract the expiry time.
	 */
	public Instant extractExpiration(String token) {

		return extractAllClaims(token).getExpiration().toInstant();
	}

	/**
	 * Validate a JWT against a user.
	 */
	public boolean isTokenValid(String token, UserDetails userDetails) {
		Claims claims = extractAllClaims(token);

		String username = claims.getSubject();

		return username.equals(userDetails.getUsername());
	}
}
