package com.example.dynamic_durvey.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.dynamic_durvey.entity.QuizAnswerDetail;
public interface QuizAnswerDetailDao extends JpaRepository<QuizAnswerDetail, Long> {
}
