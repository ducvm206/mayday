package com.ducvm.mayday.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "maubieu", schema = "public",
		uniqueConstraints = @UniqueConstraint(name = "uq_mau_bieu_phien_ban", columnNames = {"ma_code", "phien_ban"}))
@Getter
@Setter
public class MedicalFormTemplate {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ma_mau", nullable = false, updatable = false)
	private Long id;

	@Column(name = "ma_code", nullable = false, length = 50)
	private String code;

	@Column(name = "phien_ban", nullable = false)
	private Integer version;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "loai_mau", nullable = false)
	private MedicalFormType templateType;

	@Column(name = "ten_mau", nullable = false, length = 200)
	private String name;

	@Column(name = "mo_ta", columnDefinition = "text")
	private String description;

	@Column(name = "trang_thai", nullable = false, length = 20)
	private String status = "NHAP";

	@Column(name = "ma_nguoi_tao")
	private Long createdByPersonId;

	@Column(name = "thoi_diem_tao", nullable = false, insertable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "thoi_diem_cap_nhat", nullable = false, insertable = false, updatable = false)
	private Instant updatedAt;

	@Column(name = "thoi_diem_phat_hanh")
	private Instant publishedAt;
}
