package com.bodytalk.controller;

import com.bodytalk.dto.MemberDto;
import com.bodytalk.service.PageDataService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.LocalDate;

/** 모든 화면에 공통으로 넣는 값: 오늘 날짜, 로그인 회원(me), 관리자 여부 */
@ControllerAdvice
public class GlobalModel {

    public static final String LOGIN_ID = "loginId";

    private final PageDataService data;

    public GlobalModel(PageDataService data) { this.data = data; }

    @ModelAttribute("today")
    public LocalDate today() { return LocalDate.now(); }

    @ModelAttribute("me")
    public MemberDto me(HttpSession session) {
        Object id = session.getAttribute(LOGIN_ID);
        return id == null ? null : data.member(id.toString());
    }

    @ModelAttribute("isAdmin")
    public boolean isAdmin(HttpSession session) {
        MemberDto m = me(session);
        return m != null && m.isAdmin();
    }
}
