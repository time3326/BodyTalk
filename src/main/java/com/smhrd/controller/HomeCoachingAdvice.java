package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.AiRecommendDto;
import com.smhrd.dto.ProfileDto;
import com.smhrd.service.CoachingService;
import com.smhrd.service.PageDataService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * 홈(/home) 화면에 오늘 저장된 AI 추천(rec)을 넣어 준다. HomeController는 건드리지 않는다.
 * 추천은 오늘 날짜 체성분을 저장할 때 만들어진다. 오늘 추천이 없으면 rec = null → 홈 카드에서 '체성분 입력하기'를 보여 준다.
 */
@ControllerAdvice(assignableTypes = HomeController.class)
public class HomeCoachingAdvice {

    private final CoachingService coaching;
    private final PageDataService data;

    public HomeCoachingAdvice(CoachingService coaching, PageDataService data) {
        this.coaching = coaching;
        this.data = data;
    }

    /** 코칭 범위 DIET(식단만) / EXERCISE(운동만) / BOTH. 홈 추천 카드(card-body.jspf)가 식단·운동 칸을 고르는 데 씀 */
    @ModelAttribute("coachScope")
    public String coachScope(HttpServletRequest req, HttpSession session) {
        if (!req.getRequestURI().endsWith("/home")) return null;
        String id = loginId(session);
        if (id == null) return null;
        ProfileDto p = data.profile(id);
        return p == null || p.coachingScope == null || p.coachingScope.isBlank() ? "BOTH" : p.coachingScope;
    }

    @ModelAttribute("rec")
    public AiRecommendDto rec(HttpServletRequest req, HttpSession session) {
        if (!req.getRequestURI().endsWith("/home")) return null;   // 리포트·내 정보 화면에서는 조회 안 함
        String id = loginId(session);
        return id == null ? null : coaching.today(id);
    }
}
