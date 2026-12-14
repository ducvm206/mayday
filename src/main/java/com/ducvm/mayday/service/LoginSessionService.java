package com.ducvm.mayday.service;

import com.ducvm.mayday.dataset.SessionTokens;
import com.ducvm.mayday.entity.Account;
import com.ducvm.mayday.entity.LoginSession;
import com.ducvm.mayday.entity.RefreshToken;
import com.ducvm.mayday.exception.ApiException;
import com.ducvm.mayday.repository.AccountRepository;
import com.ducvm.mayday.repository.LoginSessionRepository;
import com.ducvm.mayday.repository.RefreshTokenRepository;
import com.ducvm.mayday.security.CustomUserDetails;
import com.ducvm.mayday.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LoginSessionService {
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();
	private static final String LOGOUT_REASON = "DANG_XUAT";
	private static final String PASSWORD_CHANGE_REASON = "DOI_MAT_KHAU";
	private static final String ADMIN_REASON = "QUAN_TRI";

	private final AccountRepository accountRepository;
	private final LoginSessionRepository sessionRepository;
	private final RefreshTokenRepository refreshTokenRepository;
	private final JwtService jwtService;
	private final UserDetailsService userDetailsService;
	private final Clock clock;

	@Value("${auth.session-expiration-ms:2592000000}")
	private long sessionExpirationMillis;

	@Value("${auth.refresh-token-expiration-ms:2592000000}")
	private long refreshTokenExpirationMillis;

	@Transactional
	public SessionTokens openSession(UserDetails userDetails) {
		if (!(userDetails instanceof CustomUserDetails custom)) {
			throw new IllegalArgumentException("Expected Mayday CustomUserDetails");
		}
		if (sessionExpirationMillis <= 0 || refreshTokenExpirationMillis <= 0) {
			throw new IllegalStateException("Session and refresh token lifetimes must be positive");
		}

		Account account = custom.getAccount();
		Instant now = clock.instant();
		LoginSession session = new LoginSession();
		session.setAccount(account);
		session.setLastActiveAt(now);
		session.setExpiresAt(now.plusMillis(sessionExpirationMillis));
		session = sessionRepository.saveAndFlush(session);

		String refreshToken = createOpaqueToken();
		RefreshToken refresh = new RefreshToken();
		refresh.setSession(session);
		refresh.setTokenHash(hashToken(refreshToken));
		refresh.setExpiresAt(min(session.getExpiresAt(), now.plusMillis(refreshTokenExpirationMillis)));
		refreshTokenRepository.save(refresh);

		return new SessionTokens(jwtService.generateToken(userDetails, session.getId()), refreshToken);
	}

	@Transactional(readOnly = true)
	public boolean isActive(Long sessionId, String username) {
		return sessionId != null && username != null
				&& sessionRepository.existsByIdAndAccount_UsernameAndRevokedAtIsNullAndExpiresAtAfter(
					sessionId, username, clock.instant());
	}

	@Transactional
	public boolean touch(Long sessionId, String username) {
		return sessionId != null && username != null
				&& sessionRepository.touchIfActive(sessionId, username, clock.instant()) == 1;
	}

	@Transactional
	public void revokeAccessToken(String accessToken) {
		Long sessionId = jwtService.extractSessionId(accessToken);
		LoginSession session = sessionRepository.findByIdForUpdate(sessionId)
				.orElseThrow(() -> new JwtException("Login session does not exist"));
		if (session.getRevokedAt() != null || !session.getExpiresAt().isAfter(clock.instant())) {
			throw new JwtException("Login session has already ended");
		}
		revoke(session, LOGOUT_REASON);
	}

	@Transactional
	public void revokeAllForUsername(String username, boolean passwordChanged) {
		Account account = accountRepository.findByUsernameWithRole(username)
				.orElseThrow(() -> new UsernameNotFoundException("Account not found"));
		String reason = passwordChanged ? PASSWORD_CHANGE_REASON : ADMIN_REASON;
		for (LoginSession session : sessionRepository.findActiveForAccountForUpdate(account.getId())) {
			revoke(session, reason);
		}
	}

	private void revoke(LoginSession session, String reason) {
		Instant now = clock.instant();
		session.setRevokedAt(now);
		session.setRevocationReason(reason);
		sessionRepository.save(session);
		List<RefreshToken> unused = refreshTokenRepository.findUnusedForSessionForUpdate(session.getId());
		unused.forEach(token -> token.setUsedAt(now));
		refreshTokenRepository.saveAll(unused);
	}

	/**
	 * Rotate a refresh token atomically. Reuse of a consumed token revokes the
	 * owning session; no raw refresh token is ever written to the database.
	 */
	@Transactional(noRollbackFor = JwtException.class)
	public SessionTokens rotate(String rawRefreshToken) {
		if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
			throw new JwtException("Refresh token is required");
		}
		RefreshToken found = refreshTokenRepository.findByTokenHash(hashToken(rawRefreshToken))
				.orElseThrow(() -> new JwtException("Refresh token is invalid"));
		LoginSession session = sessionRepository.findByIdForUpdate(found.getSession().getId())
				.orElseThrow(() -> new JwtException("Login session does not exist"));
		RefreshToken current = refreshTokenRepository.findByIdForUpdate(found.getId())
				.orElseThrow(() -> new JwtException("Refresh token is invalid"));
		Instant now = clock.instant();

		if (current.getUsedAt() != null) {
			if (session.getRevokedAt() == null) revoke(session, ADMIN_REASON);
			throw new JwtException("Refresh token reuse detected");
		}
		if (session.getRevokedAt() != null || !session.getExpiresAt().isAfter(now)
				|| !current.getExpiresAt().isAfter(now)) {
			throw new JwtException("Refresh token has expired or been revoked");
		}

		current.setUsedAt(now);
		refreshTokenRepository.saveAndFlush(current);
		session.setLastActiveAt(now);
		sessionRepository.save(session);

		Account account = accountRepository.findById(session.getAccount().getId())
				.orElseThrow(() -> new UsernameNotFoundException("Account not found"));
		if (!Boolean.TRUE.equals(account.getActive())) {
			revoke(session, ADMIN_REASON);
			throw new JwtException("Account is inactive");
		}
		UserDetails details = userDetailsService.loadUserByUsername(account.getUsername());
		String nextRaw = createOpaqueToken();
		RefreshToken next = new RefreshToken();
		next.setSession(session);
		next.setTokenHash(hashToken(nextRaw));
		next.setExpiresAt(min(session.getExpiresAt(), now.plusMillis(refreshTokenExpirationMillis)));
		refreshTokenRepository.save(next);
		return new SessionTokens(jwtService.generateToken(details, session.getId()), nextRaw);
	}

	private String createOpaqueToken() {
		byte[] bytes = new byte[32];
		SECURE_RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private byte[] hashToken(String rawToken) {
		try {
			return MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8));
		} catch (NoSuchAlgorithmException impossible) {
			throw new IllegalStateException("SHA-256 is not available", impossible);
		}
	}

	private Instant min(Instant first, Instant second) {
		return first.isBefore(second) ? first : second;
	}
}
