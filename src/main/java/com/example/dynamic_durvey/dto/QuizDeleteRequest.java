package com.example.dynamic_durvey.dto;

import java.util.List;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
// 批次刪除問卷請求 DTO
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class QuizDeleteRequest {
	@NotEmpty(message = "刪除的問卷 ID 清單不得為空")
	private List<Long> ids;
}
