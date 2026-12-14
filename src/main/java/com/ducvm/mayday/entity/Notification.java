package com.ducvm.mayday.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "thongbao", schema = "public")
@Getter
@Setter
public class Notification {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ma_thong_bao", nullable = false, updatable = false)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ma_tai_khoan", nullable = false)
	private Account account;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ma_loai_thong_bao", nullable = false)
	private NotificationType type;

	@Column(name = "ma_ung_dung", length = 50)
	private String applicationCode;

	@Column(name = "tieu_de", nullable = false, length = 200)
	private String title;

	@Column(name = "noi_dung", columnDefinition = "text")
	private String body;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "du_lieu", columnDefinition = "jsonb")
	private JsonNode data;

	@Column(name = "thoi_diem_tao", nullable = false, insertable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "thoi_diem_doc")
	private Instant readAt;

	@Column(name = "thoi_diem_xoa")
	private Instant deletedAt;
}
