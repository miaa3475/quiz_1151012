package com.example.dynamic_durvey.service;

import com.example.dynamic_durvey.dao.QuizUserDao;
import com.example.dynamic_durvey.dto.*;
import com.example.dynamic_durvey.entity.QuizUser;
import com.example.dynamic_durvey.exception.GlobalExceptionHandler.*;
import com.example.dynamic_durvey.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final QuizUserDao users;
    private final PasswordEncoder encoder;
    private final JwtUtil jwt;

    public void register(UserRegisterRequest input) {
        String hash = encoder.encode(input.getPassword());
        try {
            users.insertUser(input.getAccount().strip(), hash, input.getName().strip(),
                    input.getPhone().strip(), input.getEmail().strip());
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("帳號或電子郵件已註冊");
        }
    }

    public UserLoginResponse login(UserLoginRequest input) {
        QuizUser user = users.findById(input.getAccount().strip())
                .filter(u -> u.isEnabled() && encoder.matches(input.getPassword(), u.getPassword()))
                .orElseThrow(() -> new UnauthorizedException("帳號或密碼錯誤"));
        return new UserLoginResponse(jwt.generateToken(user.getAccount(),user.getSessionVersion()), user.getAccount(), user.getName());
    }
}
