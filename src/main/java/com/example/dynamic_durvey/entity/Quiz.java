package com.example.dynamic_durvey.entity;

import java.time.LocalDate;
import java.util.List;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "quiz")
public class Quiz {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
    @Column(name="creator_account", nullable=false, updatable=false, length=50)
    private String creatorAccount;
	@Column(nullable = false, length = 200)
	private String title;
	@Column(columnDefinition = "TEXT", nullable = false)
	private String description;
	@Column(name = "start_date", nullable = false)
	private LocalDate startDate;
	@Column(name = "end_date", nullable = false)
	private LocalDate endDate;
    @Column(name = "stopped_at")
    private java.time.LocalDateTime stoppedAt;
	@Column(nullable = false)
	private Boolean isPublished = false;
	// 雙向一對多：cascade = ALL 連動儲存/刪除；orphanRemoval = true 在受管實體中移除子項時同步刪除
	@OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<Question> questions;
}

