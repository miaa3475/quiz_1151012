package com.example.dynamic_durvey.controller;

import com.example.dynamic_durvey.dto.ApiResponse;
import com.example.dynamic_durvey.service.SurveyService;
import com.example.dynamic_durvey.exception.GlobalExceptionHandler.ConflictException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/surveys/member")
@RequiredArgsConstructor
public class MemberController {
    private final JdbcTemplate db;
    private final PasswordEncoder encoder;
    private final SurveyService surveys;

    record Profile(@NotBlank @Size(max=100) String name, @NotBlank @Size(max=50) String phone,
                   @Email @NotBlank @Size(max=100) String email) {}
    record Password(@NotBlank @Size(max=128) String current, @NotBlank @Size(min=8,max=128) String next) {}
    record Status(@NotBlank String account, @NotNull Boolean enabled) {}
    record Member(String account,String name,String role,boolean enabled) {}

    @GetMapping("/profile")
    public ApiResponse<?> profile(Principal p) {
        return ApiResponse.success("OK",db.queryForObject("select name,phone,email from quiz_user where account=?",
            (r,i)->new Profile(r.getString(1),r.getString(2),r.getString(3)),p.getName()));
    }

    @PostMapping("/profile")
    public ApiResponse<?> update(Principal p,@Valid @RequestBody Profile form) {
        try {
            db.update("update quiz_user set name=?,phone=?,email=? where account=?",
                form.name().strip(),form.phone().strip(),form.email().strip(),p.getName());
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new ConflictException("此信箱已被使用");
        }
        return ApiResponse.success("已更新",null);
    }

    @Transactional
    @PostMapping("/password")
    public ApiResponse<?> change(Principal p,@Valid @RequestBody Password input) {
        String hash=db.queryForObject("select password from quiz_user where account=? for update",String.class,p.getName());
        if (!encoder.matches(input.current(),hash)) throw new ConflictException("目前密碼錯誤");
        if (input.current().equals(input.next())) throw new ConflictException("請使用不同的新密碼");
        db.update("update quiz_user set password=?,session_version=session_version+1 where account=?",
            encoder.encode(input.next()),p.getName());
        return ApiResponse.success("請重新登入",null);
    }

    private void requireAdmin(Principal p) {
        if (!surveys.manages(p.getName())) throw new AccessDeniedException("僅限管理員");
    }

    @GetMapping("/users")
    public ApiResponse<?> users(Principal p) {
        requireAdmin(p);
        return ApiResponse.success("OK",db.query("select account,name,role,enabled from quiz_user order by role,account",
            (r,i)->new Member(r.getString(1),r.getString(2),r.getString(3),r.getBoolean(4))));
    }

    @PostMapping("/users")
    public ApiResponse<?> toggle(Principal p,@Valid @RequestBody Status input) {
        requireAdmin(p);
        if(db.update("update quiz_user set enabled=?,session_version=session_version+1 where account=? and role='USER' and enabled<>?",
            input.enabled(),input.account(),input.enabled())!=1) throw new ConflictException("無法變更此帳號狀態");
        return ApiResponse.success("已更新",null);
    }

    record Answer(String title,List<String> values) {}
    record Entry(long id,String title,String time,List<Answer> answers) {}
    @GetMapping("/history")
    public ApiResponse<?> history(Principal p) {
        Map<Long,Entry> entries=new LinkedHashMap<>();
        Map<Long,Answer> byQuestion=new HashMap<>();
        db.query("""
            select s.id,z.title,s.submit_time,q.id,q.title,coalesce(o.option_text,d.answer_text)
            from quiz_submission s join quiz z on s.quiz_id=z.id join question q on q.quiz_id=z.id
            left join quiz_answer_detail d on d.submission_id=s.id and d.question_id=q.id
            left join question_option o on o.id=d.selected_option_id
            where s.user_account=? order by s.id desc,q.question_no,o.option_no
            """,r->{
                long id=r.getLong(1),qid=r.getLong(4);
                if (!entries.containsKey(id)) entries.put(id,new Entry(id,r.getString(2),r.getString(3),new ArrayList<>()));
                if (!byQuestion.containsKey(qid)) {
                    Answer a=new Answer(r.getString(5),new ArrayList<>());
                    byQuestion.put(qid,a);
                    entries.get(id).answers().add(a);
                }
                if(r.getString(6)!=null) byQuestion.get(qid).values().add(r.getString(6));
            },p.getName());
        return ApiResponse.success("OK",entries.values());
    }
}
