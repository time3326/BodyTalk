package com.smhrd.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** 로그인하지 않은 채로 내부 화면에 들어오면 /login으로 보낸다 */
@Configuration
public class LoginCheck implements WebMvcConfigurer, HandlerInterceptor {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this)
                .addPathPatterns("/**")
                .excludePathPatterns("/", "/login", "/signup", "/signup/**", "/logout", "/plan",
                        "/css/**", "/js/**", "/img/**", "/favicon.ico", "/error");
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws Exception {
        var session = req.getSession(false);
        if (session != null && session.getAttribute(GlobalModel.LOGIN_ID) != null) return true;
        res.sendRedirect(req.getContextPath() + "/login");
        return false;
    }
}
