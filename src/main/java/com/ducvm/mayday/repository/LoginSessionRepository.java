package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.LoginSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface LoginSessionRepository extends JpaRepository<LoginSession, Long> {
	boolean existsByIdAndAccount_UsernameAndRevokedAtIsNullAndExpiresAtAfter(
			Long sessionId, String username, Instant now);

	@Modifying
	@Query("""
		UPDATE LoginSession s SET s.lastActiveAt = :now
		WHERE s.id = :sessionId AND s.account.username = :username
		  AND s.revokedAt IS NULL AND s.expiresAt > :now
		""")
	int touchIfActive(
			@Param("sessionId") Long sessionId,
			@Param("username") String username,
			@Param("now") Instant now);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT s FROM LoginSession s WHERE s.id = :id")
	Optional<LoginSession> findByIdForUpdate(@Param("id") Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
		SELECT s FROM LoginSession s
		WHERE s.account.id = :accountId AND s.revokedAt IS NULL
		""")
	List<LoginSession> findActiveForAccountForUpdate(@Param("accountId") Long accountId);
}
