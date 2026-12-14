package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.RefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
	@Query("SELECT r FROM RefreshToken r WHERE r.tokenHash = :hash")
	Optional<RefreshToken> findByTokenHash(@Param("hash") byte[] hash);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT r FROM RefreshToken r WHERE r.id = :id")
	Optional<RefreshToken> findByIdForUpdate(@Param("id") Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT r FROM RefreshToken r WHERE r.session.id = :sessionId AND r.usedAt IS NULL")
	List<RefreshToken> findUnusedForSessionForUpdate(@Param("sessionId") Long sessionId);
}
