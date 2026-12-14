package com.ducvm.mayday.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "refreshtoken", schema = "public", indexes = {
		@Index(name = "idx_refresh_token_phien", columnList = "ma_phien_dang_nhap")
}, uniqueConstraints = {
		@UniqueConstraint(name = "uq_refresh_token_hash", columnNames = "token_hash")
})
@Getter
@Setter
public class RefreshToken {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ma_refresh_token", nullable = false)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ma_phien_dang_nhap", nullable = false)
	private LoginSession session;

	@Column(name = "token_hash", nullable = false, columnDefinition = "bytea")
	private byte[] tokenHash;

	@Column(name = "thoi_diem_tao", nullable = false, insertable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "thoi_diem_het_han", nullable = false)
	private Instant expiresAt;

	@Column(name = "thoi_diem_da_su_dung")
	private Instant usedAt;
}
