package com.example.dynamic_durvey.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.dynamic_durvey.entity.Quiz;
public interface QuizDao extends JpaRepository<Quiz, Long> {
}
