package com.example.dynamic_durvey.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.dynamic_durvey.entity.QuestionOption;
public interface QuestionOptionDao extends JpaRepository<QuestionOption, Long> {
}
