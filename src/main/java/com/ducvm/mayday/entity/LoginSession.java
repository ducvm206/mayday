package com.ducvm.mayday.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "phiendangnhap", schema = "public", indexes = {
		@Index(name = "idx_phien_dang_nhap_tai_khoan", columnList = "ma_tai_khoan")
})
@Getter
@Setter
public class LoginSession {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ma_phien_dang_nhap", nullable = false)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ma_tai_khoan", nullable = false)
	private Account account;

	@Column(name = "thoi_diem_tao", nullable = false, insertable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "thoi_diem_hoat_dong_cuoi", nullable = false)
	private Instant lastActiveAt;

	@Column(name = "thoi_diem_het_han", nullable = false)
	private Instant expiresAt;

	@Column(name = "thoi_diem_thu_hoi")
	private Instant revokedAt;

	@Column(name = "ly_do_thu_hoi", columnDefinition = "text")
	private String revocationReason;
}
