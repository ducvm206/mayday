package com.ducvm.mayday.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "luachon", schema = "public")
@Getter
@Setter
public class TemplateOption {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ma_lua_chon", nullable = false, updatable = false)
	private Long id;

	@Column(name = "ma_cau_hoi", nullable = false)
	private Long questionId;

	@Column(name = "loai_cau_hoi", nullable = false, length = 20)
	private String questionType;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumns({
			@JoinColumn(name = "ma_cau_hoi", referencedColumnName = "ma_cau_hoi", insertable = false, updatable = false),
			@JoinColumn(name = "loai_cau_hoi", referencedColumnName = "loai_cau_hoi", insertable = false, updatable = false)
	})
	private TemplateQuestion question;

	@Column(name = "ma_code", nullable = false, length = 50)
	private String code;

	@Column(name = "noi_dung", nullable = false, columnDefinition = "text")
	private String text;

	@Column(name = "thu_tu", nullable = false)
	private Integer order;
}
