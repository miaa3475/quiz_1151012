package com.example.dynamic_durvey.entity;

import java.util.List;
import com.example.dynamic_durvey.enums.QuestionType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
@Table(name = "question")
public class Question {
   @Id
   @GeneratedValue(strategy = GenerationType.IDENTITY)
   private Long id;
   @Column(nullable = false)
   private Integer questionNo;
   @Column(nullable = false)
   private String title;
   // 以字串儲存 Enum 名稱，避免調整順序時造成舊資料錯亂
   @Enumerated(EnumType.STRING)
   @Column(nullable = false, length = 20)
   private QuestionType type;
   @Column(nullable = false)
   private Boolean isRequired = false;
   @ManyToOne(fetch = FetchType.LAZY)
   @JoinColumn(name = "quiz_id", nullable = false)
   private Quiz quiz;
   @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
   private List<QuestionOption> options;
}
