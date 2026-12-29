package com.example.dynamic_durvey.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.dynamic_durvey.entity.QuizSubmission;
public interface QuizSubmissionDao extends JpaRepository<QuizSubmission, Long> {
}

