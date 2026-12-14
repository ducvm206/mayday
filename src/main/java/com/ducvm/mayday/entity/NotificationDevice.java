package com.ducvm.mayday.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "thietbinhanthongbao", schema = "public")
@Getter
@Setter
public class NotificationDevice {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ma_thiet_bi", nullable = false, updatable = false)
	private Long id;

	@Column(name = "ma_tai_khoan", nullable = false)
	private Long accountId;

	@Column(name = "ma_phien_dang_nhap")
	private Long sessionId;

	@Column(name = "ma_ung_dung", nullable = false, length = 50)
	private String applicationCode;

	@Column(name = "nha_cung_cap", nullable = false, length = 10)
	private String provider;

	@Column(name = "nen_tang", length = 10)
	private String platform;

	@Column(name = "token", nullable = false, columnDefinition = "text")
	private String token;

	@Column(name = "thoi_diem_tao", nullable = false, insertable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "thoi_diem_cap_nhat", nullable = false, insertable = false, updatable = false)
	private Instant updatedAt;

	@Column(name = "thoi_diem_vo_hieu")
	private Instant disabledAt;

	@Column(name = "ly_do_vo_hieu", length = 30)
	private String disabledReason;
}
