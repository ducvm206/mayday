package com.ducvm.mayday.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** A patient's answers to one version of a medical form. */
@Entity
@Table(name = "phieutraloi", schema = "public")
@Getter
@Setter
public class MedicalFormSubmission {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ma_phieu", nullable = false, updatable = false)
	private Long id;

	@Column(name = "ma_mau", nullable = false)
	private Long templateId;

	@Column(name = "loai_mau", nullable = false, length = 30)
	private String templateType;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ma_mau", referencedColumnName = "ma_mau", insertable = false, updatable = false)
	private MedicalFormTemplate template;

	@Column(name = "ma_benh_nhan")
	private Long patientId;

	@Column(name = "ma_ho_so")
	private Long medicalRecordId;

	@Column(name = "ma_nguoi_tra_loi")
	private Long answeredByPersonId;

	@Column(name = "trang_thai", nullable = false, length = 20)
	private String status = "DANG_TRA_LOI";

	@Column(name = "thoi_diem_tao", nullable = false, insertable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "thoi_diem_nop")
	private Instant submittedAt;
}
