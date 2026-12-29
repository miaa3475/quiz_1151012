package com.example.dynamic_durvey.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
@Getter
@Setter
public class UserLoginRequest {
   @NotBlank(message = "帳號不得為空")
   @Size(min = 1, max = 50, message = "account 長度須為 1 到 50 個字元")
   private String account;
   @NotBlank(message = "密碼不得為空")
   @Size(min = 1, max = 128, message = "password 長度須為 1 到 128 個字元")
   private String password;
}


