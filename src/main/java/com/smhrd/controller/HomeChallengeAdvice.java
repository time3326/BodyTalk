package com.smhrd.controller;

import static com.smhrd.controller.SessionKeys.loginId;

import com.smhrd.dto.ChallengeDto;
import com.smhrd.dto.DailyDto;
import com.smhrd.service.ChallengeService;
import com.smhrd.service.DailyService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.ArrayList;
import java.util.List;

/**
 * 11/18 홈(/home) '오늘의 챌린지' 값을 넣어 준다. HomeController는 건드리지 않는다 (HomeCoachingAdvice와 같은 방식).
 *  daily        : 데일리 기록 챌린지 (목표 kcal 대비 오늘 먹은 양, 연속 일수)
 *  myChallenges : 참여 중이고 진행 중(RUNNING)인 챌린지 (이번 주 남은 횟수 · 인증 일수)
 */
@ControllerAdvice(assignableTypes = HomeController.class)
public class HomeChallengeAdvice {

    private final DailyService daily;
    private final ChallengeService challenge;

    public HomeChallengeAdvice(DailyService daily, ChallengeService challenge) {
        this.daily = daily;
        this.challenge = challenge;
    }

    @ModelAttribute("daily")
    public DailyDto daily(HttpServletRequest req, HttpSession session) {
        if (!req.getRequestURI().endsWith("/home")) return null;
        String id = loginId(session);
        return id == null ? null : daily.view(id);
    }

    @ModelAttribute("myChallenges")
    public List<ChallengeDto> myChallenges(HttpServletRequest req, HttpSession session) {
        List<ChallengeDto> running = new ArrayList<>();
        if (!req.getRequestURI().endsWith("/home")) return running;
        String id = loginId(session);
        if (id == null) return running;
        for (ChallengeDto c : challenge.list(id).get("joined")) {
            if ("RUNNING".equals(c.phase)) running.add(c);
        }
        return running;
    }
}
