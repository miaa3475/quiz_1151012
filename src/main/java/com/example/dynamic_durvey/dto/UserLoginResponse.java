package com.example.dynamic_durvey.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
@Getter
@Setter
@AllArgsConstructor
public class UserLoginResponse {
	
	private String token;
	
	private String account;
	
	private String name;
}
