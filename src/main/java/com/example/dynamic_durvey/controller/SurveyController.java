package com.example.dynamic_durvey.controller;

import java.security.Principal;
import java.util.*;
import com.example.dynamic_durvey.dto.*;
import com.example.dynamic_durvey.service.SurveyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/surveys")
public class SurveyController {
    private final SurveyService surveys;

    @GetMapping
    public ApiResponse<?> list(Principal user, @RequestParam(defaultValue="false") boolean management) {
        boolean admin = user!=null && surveys.manages(user.getName());
        return ApiResponse.success("查詢成功",Map.of("admin",admin,"member",user!=null,"account",user==null?"":user.getName(),
                "favorites",user==null?List.of():surveys.favorites(user.getName()),"surveys",surveys.list(user!=null && management,user==null?null:user.getName())));
    }

    @PostMapping("/{id}/favorite")
    public ApiResponse<?> favorite(Principal p,@PathVariable long id,@RequestBody boolean state) {
        surveys.favorite(p.getName(),id,state);
        return ApiResponse.success("已更新收藏",null);
    }
    @GetMapping("/trash")
    public ApiResponse<?> trash(Principal p) {
        return ApiResponse.success("OK",surveys.trash(p.getName()));
    }
    public record PurgeRequest(String confirmation, String deletedAt) {}

    @PostMapping("/{id}/purge")
    public ApiResponse<?> purge(Principal user, @PathVariable long id, @RequestBody PurgeRequest request) {
        surveys.purge(user.getName(), id, request.confirmation(), request.deletedAt());
        return ApiResponse.success("問卷已永久刪除", null);
    }

    @PostMapping("/{id}/restore")
    public ApiResponse<?> restore(Principal p,@PathVariable long id) {
        surveys.restore(p.getName(),id);
        return ApiResponse.success("已復原",null);
    }

    @PostMapping("/save")
    public ResponseEntity<?> save(Principal user,@Valid @RequestBody SurveyForm form) {
        return ResponseEntity.ok(ApiResponse.success("已儲存",surveys.save(form,user.getName())));
    }

    @PostMapping("/{id}/stop")
    public ApiResponse<?> stop(Principal user, @PathVariable long id) {
        surveys.stop(id, user.getName());
        return ApiResponse.success("已停止填答", null);
    }

    @PostMapping("/delete")
    public ResponseEntity<?> delete(Principal user,@RequestBody Set<Long> ids) {
        surveys.delete(ids,user.getName());
        return ResponseEntity.ok(ApiResponse.success("已刪除",null));
    }

    @PostMapping("/{id}/responses")
    public ApiResponse<?> submit(Principal user,@PathVariable long id,@Valid @RequestBody SurveyForm.Reply reply) {
        surveys.submit(id,user.getName(),reply);
        return ApiResponse.success("填答成功",null);
    }
}
