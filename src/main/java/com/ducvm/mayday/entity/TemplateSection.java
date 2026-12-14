package com.ducvm.mayday.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "phanmau", schema = "public",
		uniqueConstraints = {
				@UniqueConstraint(name = "uq_phan_mau_thu_tu", columnNames = {"ma_mau", "thu_tu"}),
				@UniqueConstraint(name = "uq_phan_mau_mau", columnNames = {"ma_phan", "ma_mau"})
		})
@Getter
@Setter
public class TemplateSection {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ma_phan", nullable = false, updatable = false)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ma_mau", nullable = false)
	private MedicalFormTemplate template;

	/** Read-only scalar mapping used by composite foreign keys from cauhoi. */
	@Column(name = "ma_mau", insertable = false, updatable = false)
	private Long templateId;

	@Column(name = "tieu_de", nullable = false, length = 200)
	private String title;

	@Column(name = "mo_ta", columnDefinition = "text")
	private String description;

	@Column(name = "thu_tu", nullable = false)
	private Integer order;
}
