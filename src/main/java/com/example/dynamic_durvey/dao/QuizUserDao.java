package com.example.dynamic_durvey.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.dynamic_durvey.entity.QuizUser;
public interface QuizUserDao extends JpaRepository<QuizUser, String> {
    // 帳號是自訂主鍵，使用 INSERT 避免 merge 覆寫既有帳號。
    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query(value = """
            INSERT INTO quiz_user (account, password, name, phone, email, role, enabled, session_version)
            VALUES (?1, ?2, ?3, ?4, ?5, 'USER', true, 0)
            """, nativeQuery = true)
    void insertUser(String account, String hash, String name, String phone, String email);
}
