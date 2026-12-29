package com.example.dynamic_durvey.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
@Getter
@Setter
public class UserRegisterRequest {
   @NotBlank(message = "帳號不得為空")
   @Size(min = 1, max = 50, message = "account 長度須為 1 到 50 個字元")
   private String account;
   @NotBlank(message = "密碼不得為空")
   @Size(min = 8, max = 128, message = "password 長度須為 8 到 128 個字元")
   private String password;
   @NotBlank(message = "姓名不得為空")
   @Size(min = 1, max = 100, message = "name 長度須為 1 到 100 個字元")
   private String name;
   @NotBlank(message = "電話不得為空")
   @Size(min = 1, max = 50, message = "phone 長度須為 1 到 50 個字元")
   private String phone;
   @NotBlank(message = "Email 不得為空")
   @Email(message = "Email 格式不正確")
   @Size(min = 1, max = 100, message = "email 長度須為 1 到 100 個字元")
   private String email;
}

