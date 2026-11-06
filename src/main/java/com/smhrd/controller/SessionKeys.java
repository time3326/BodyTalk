package com.smhrd.controller;

import com.smhrd.dto.MemberDto;
import com.smhrd.service.PageDataService;
import jakarta.servlet.http.HttpSession;

/**
 * 여러 컨트롤러가 같이 쓰는 세션(로그인 정보) 도우미.
 * 세션 이름을 한 곳에 모아 두어서 컨트롤러끼리 이름이 어긋나지 않게 한다.
 */
public final class SessionKeys {

    private SessionKeys() {}

    /**
     * 온보딩에서 정한 목표를 잠깐 보관하는 이름.
     * OnboardingController(목표 설정)가 넣고, RecordController(첫 체성분 저장)가 꺼내 DB에 저장한다.
     */
    public static final String PENDING_GOAL = "pendingGoal";

    /** 로그인한 회원 아이디 (없으면 null) */
    public static String loginId(HttpSession session) {
        Object id = session.getAttribute(GlobalModel.LOGIN_ID);
        return id == null ? null : id.toString();
    }

    /** 로그인한 회원이 관리자인지 */
    public static boolean isAdmin(PageDataService data, HttpSession session) {
        MemberDto m = data.member(loginId(session));
        return m != null && m.isAdmin();
    }
}
