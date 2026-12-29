package com.example.dynamic_durvey.controller;

import com.example.dynamic_durvey.dto.*;
import com.example.dynamic_durvey.service.AuthService;
import jakarta.validation.Valid;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Void> register(@Valid @RequestBody UserRegisterRequest input) {
        auth.register(input);
        return ApiResponse.success("註冊成功", null);
    }

    @PostMapping("/login")
    public ApiResponse<UserLoginResponse> login(@Valid @RequestBody UserLoginRequest input) {
        return ApiResponse.success("登入成功", auth.login(input));
    }

    @GetMapping("/me")
    public ApiResponse<String> me(Principal principal) {
        return ApiResponse.success("已登入", principal.getName());
    }
}
