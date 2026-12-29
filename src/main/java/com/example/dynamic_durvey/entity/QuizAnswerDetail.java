package com.example.dynamic_durvey.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
@Table(name = "quiz_answer_detail")
public class QuizAnswerDetail {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@Column(name = "submission_id", nullable = false)
	private Long submissionId;
	@Column(name = "question_id", nullable = false)
	private Long questionId;
	@Column(name = "selected_option_id")
	private Long selectedOptionId; // 選擇題選項 ID（簡答題為 null）
	@Column(name = "answer_text", columnDefinition = "TEXT")
	private String answerText; // 簡答題作答內容（選擇題為 null）
}
