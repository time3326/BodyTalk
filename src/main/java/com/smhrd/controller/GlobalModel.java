package com.smhrd.controller;

import com.smhrd.dto.MemberDto;
import com.smhrd.service.PageDataService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.LocalDate;

/** 모든 화면에 공통으로 넣는 값: 오늘 날짜, 로그인 회원(me, 세션에서 꺼냄), 관리자 여부 */
@ControllerAdvice
public class GlobalModel {

    public static final String LOGIN_ID = "loginId";

    private final PageDataService data;

    public GlobalModel(PageDataService data) { this.data = data; }

    @ModelAttribute("today")
    public LocalDate today() { return LocalDate.now(); }

    @ModelAttribute("me")
    public MemberDto me(HttpSession session) {
        return SessionKeys.loginMember(data, session);
    }

    @ModelAttribute("isAdmin")
    public boolean isAdmin(HttpSession session) {
        MemberDto m = me(session);
        return m != null && m.isAdmin();
    }
}
