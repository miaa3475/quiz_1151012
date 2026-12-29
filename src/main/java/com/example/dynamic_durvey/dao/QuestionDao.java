package com.example.dynamic_durvey.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.dynamic_durvey.entity.Question;
public interface QuestionDao extends JpaRepository<Question, Long> {
}

