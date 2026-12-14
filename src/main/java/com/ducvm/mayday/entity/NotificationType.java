package com.ducvm.mayday.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "danhmucloaithongbao", schema = "public")
@Getter
@Setter
public class NotificationType {
	@Id
	@Column(name = "ma_loai_thong_bao", length = 30)
	private String code;

	@Column(name = "ten_loai", nullable = false, length = 150)
	private String name;

	@Column(name = "mo_ta", columnDefinition = "text")
	private String description;
}
