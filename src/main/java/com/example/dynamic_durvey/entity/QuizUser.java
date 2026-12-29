package com.example.dynamic_durvey.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "quiz_user")
public class QuizUser {
	@Id
	@Column(length = 50, nullable = false)
	private String account;
    @Column(nullable=false) private boolean enabled = true;
    @Column(nullable=false) private int sessionVersion;
    @Column(nullable=false, length=10)
    private String role = "USER";
	@Column(nullable = false)
	private String password; // 儲存 Argon2 雜湊字串
	@Column(nullable = false, length = 100)
	private String name;
	@Column(nullable = false, length = 50)
	private String phone;
	@Column(nullable = false, length = 100, unique = true)
	private String email;
}
