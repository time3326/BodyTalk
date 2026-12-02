package com.smhrd.controller;

import com.smhrd.service.PageDataService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 로그인하지 않은 채로 내부 화면에 들어오면 /login으로 보낸다.
 * 11/26 관리자 계정은 회원 화면(홈·기록·AI 코치·챌린지·리포트·내 정보·고객센터 등)을 쓰지 않고 /admin 화면만 쓴다 (멘토 피드백)
 */
@Configuration
public class LoginCheck implements WebMvcConfigurer, HandlerInterceptor {

    private final PageDataService data;

    public LoginCheck(@org.springframework.context.annotation.Lazy PageDataService data) { this.data = data; }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this)
                .addPathPatterns("/**")
                .excludePathPatterns("/", "/login", "/signup", "/signup/**", "/find", "/find/**", "/logout", "/plan",
                        "/css/**", "/js/**", "/img/**", "/favicon.ico", "/error");
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        var session = req.getSession(false);
        if (session != null && session.getAttribute(GlobalModel.LOGIN_ID) != null) {
            String path = req.getRequestURI().substring(req.getContextPath().length());
            if (!path.startsWith("/admin") && SessionKeys.isAdmin(data, session)) {
                res.sendRedirect(req.getContextPath() + "/admin/inquiries?msg="
                        + java.net.URLEncoder.encode("관리자 계정은 회원 화면을 쓸 수 없어요", java.nio.charset.StandardCharsets.UTF_8));
                return false;
            }
            return true;
        }
        res.sendRedirect(req.getContextPath() + "/login");
        return false;
    }
}
