package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.AiRecommendDto;
import com.smhrd.service.CoachingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * 홈(/home) 화면에 가장 최근에 저장된 AI 추천(rec)을 넣어 준다. HomeController는 건드리지 않는다.
 * 추천은 체성분을 저장할 때 만들어진다. 저장된 추천이 없으면 rec = null → 홈 카드에서 '체성분 입력하기'를 보여 준다.
 */
@ControllerAdvice(assignableTypes = HomeController.class)
public class HomeCoachingAdvice {

    private final CoachingService coaching;

    public HomeCoachingAdvice(CoachingService coaching) {
        this.coaching = coaching;
    }

    @ModelAttribute("rec")
    public AiRecommendDto rec(HttpServletRequest req, HttpSession session) {
        if (!req.getRequestURI().endsWith("/home")) return null;   // 리포트·내 정보 화면에서는 조회 안 함
        String id = loginId(session);
        return id == null ? null : coaching.latest(id);
    }
}
