package com.smhrd.controller;

import com.smhrd.service.AiServerException;
import com.smhrd.service.RecommendService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 스프링 → AI 서버 연결 확인용 임시 컨트롤러 (JSON으로 바로 보여 줌).
 * 로그인 검사 없이 누구나 호출할 수 있고 호출할 때마다 OpenAI 비용이 드니까,
 * 화면 연결이 끝나면 이 파일은 꼭 삭제하세요.
 */
@RestController
@RequestMapping("/ai-test")
public class AiTestController {

    private final RecommendService recommend;

    public AiTestController(RecommendService recommend) {
        this.recommend = recommend;
    }

    @GetMapping("/recommend")
    public ResponseEntity<?> recommend(@RequestParam String memberId) {
        try {
            return ResponseEntity.ok(recommend.recommend(memberId));
        } catch (IllegalStateException e) {            // 체성분 없음 등 준비 안 됨
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (AiServerException e) {                // AI 서버 연결·응답 문제
            return ResponseEntity.status(502).body(Map.of("error", e.getMessage()));
        }
    }
}
