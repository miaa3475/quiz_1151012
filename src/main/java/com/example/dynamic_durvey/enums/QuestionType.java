package com.example.dynamic_durvey.enums;

import com.fasterxml.jackson.annotation.JsonFormat;
//加上這個設定後，即使前端傳入 "single" 或 "Single"，也能正確對應到 SINGLE
@JsonFormat(with = JsonFormat.Feature.ACCEPT_CASE_INSENSITIVE_VALUES)
public enum QuestionType {
	STAR, SCALE, DROPDOWN, SINGLE, // 單選
	MULTIPLE, // 多選
	TEXT // 簡答
}
