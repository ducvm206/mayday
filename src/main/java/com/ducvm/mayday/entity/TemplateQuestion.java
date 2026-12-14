package com.ducvm.mayday.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;

@Entity
@Table(name = "cauhoi", schema = "public", uniqueConstraints = {
		@UniqueConstraint(name = "uq_cau_hoi_mau", columnNames = {"ma_cau_hoi", "ma_mau"}),
		@UniqueConstraint(name = "uq_cau_hoi_loai", columnNames = {"ma_cau_hoi", "loai_cau_hoi"})
})
@Getter
@Setter
public class TemplateQuestion {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ma_cau_hoi", nullable = false, updatable = false)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumns({
			@JoinColumn(name = "ma_phan", referencedColumnName = "ma_phan", nullable = false),
			@JoinColumn(name = "ma_mau", referencedColumnName = "ma_mau", nullable = false)
	})
	private TemplateSection section;

	@Column(name = "ma_mau", insertable = false, updatable = false)
	private Long templateId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "ma_mau", insertable = false, updatable = false)
	private MedicalFormTemplate template;

	@Column(name = "ma_code", nullable = false, length = 50)
	private String code;

	@Column(name = "noi_dung", nullable = false, columnDefinition = "text")
	private String text;

	@Column(name = "loai_cau_hoi", nullable = false, length = 20)
	private String type;

	@Column(name = "bat_buoc", nullable = false)
	private Boolean required = true;

	@Column(name = "thu_tu", nullable = false)
	private Integer order;

	@Column(name = "don_vi", length = 30)
	private String unit;

	@Column(name = "gia_tri_nho_nhat")
	private BigDecimal minimum;

	@Column(name = "gia_tri_lon_nhat")
	private BigDecimal maximum;

	@Column(name = "ma_cau_hoi_cha")
	private Long parentQuestionId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumns({
			@JoinColumn(name = "ma_cau_hoi_cha", referencedColumnName = "ma_cau_hoi", insertable = false, updatable = false),
			@JoinColumn(name = "ma_mau", referencedColumnName = "ma_mau", insertable = false, updatable = false)
	})
	private TemplateQuestion parentQuestion;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "dieu_kien_hien_thi", columnDefinition = "jsonb")
	private JsonNode displayCondition;
}
