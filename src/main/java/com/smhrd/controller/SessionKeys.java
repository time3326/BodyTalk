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

    /**
     * 로그인한 회원 정보(MemberDto) 전체를 담아 두는 이름. 로그인·가입 때 넣고, 로그아웃 때 세션과 함께 사라진다.
     * 회원 정보를 고치는 곳(예: 복용 약 저장)에서는 저장 뒤 refreshMember()를 불러 세션 값도 새로 고친다.
     */
    public static final String LOGIN_MEMBER = "loginMember";

    /** 로그인 처리: 세션에 아이디와 회원 정보를 같이 넣는다 */
    public static void login(HttpSession session, MemberDto member) {
        session.setAttribute(GlobalModel.LOGIN_ID, member.memberId);
        session.setAttribute(LOGIN_MEMBER, member);
    }

    /**
     * 세션의 로그인 회원 정보. 세션에 아이디만 있고 정보가 없으면(서버 재시작 등) DB에서 다시 읽어 넣는다.
     * 로그인하지 않았으면 null.
     */
    public static MemberDto loginMember(PageDataService data, HttpSession session) {
        Object saved = session.getAttribute(LOGIN_MEMBER);
        if (saved instanceof MemberDto m) return m;
        String id = loginId(session);
        if (id == null) return null;
        MemberDto m = data.member(id);
        if (m != null) session.setAttribute(LOGIN_MEMBER, m);
        return m;
    }

    /** 회원 정보를 DB에서 다시 읽어 세션 값을 새로 고친다 (회원 정보 수정 후에 부르기) */
    public static void refreshMember(PageDataService data, HttpSession session) {
        session.removeAttribute(LOGIN_MEMBER);
        loginMember(data, session);
    }

    /** 로그인한 회원 아이디 (없으면 null) */
    public static String loginId(HttpSession session) {
        Object id = session.getAttribute(GlobalModel.LOGIN_ID);
        return id == null ? null : id.toString();
    }

    /** 로그인한 회원이 관리자인지 */
    public static boolean isAdmin(PageDataService data, HttpSession session) {
        MemberDto m = loginMember(data, session);
        return m != null && m.isAdmin();
    }
}
