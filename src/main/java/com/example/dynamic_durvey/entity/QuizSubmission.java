package com.example.dynamic_durvey.entity;

import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "quiz_submission", uniqueConstraints = {
		// 與 DB 唯一鍵同步：確保同一帳號對同一問卷只能送出一次
		@UniqueConstraint(name = "uk_quiz_submission_quiz_user", columnNames = { "quiz_id", "user_account" }) })
public class QuizSubmission {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@Column(name = "quiz_id", nullable = false)
	private Long quizId;
	@Column(name = "user_account", length = 50, nullable = false)
	private String userAccount;
	@Column(name = "submit_time", nullable = false)
	private LocalDateTime submitTime;
	// 若改走 JPA save() 寫入主檔且未填 submitTime，自動補上送出時間
	@PrePersist
	protected void onCreate() {
		if (this.submitTime == null) {
			this.submitTime = LocalDateTime.now();
		}
	}
}

