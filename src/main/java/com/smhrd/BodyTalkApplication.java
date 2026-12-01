package com.smhrd;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BodyTalkApplication {

    public static void main(String[] args) {
        // 서버가 어디에 있든(Render는 UTC) 날짜를 한국 시간 기준으로 계산한다.
        // LocalDate.now()가 한국 자정에 바뀌어서, '오늘만 제외' 목록·오늘 체성분·오늘 추천이 자정에 초기화된다.
        // 반드시 SpringApplication.run() 보다 먼저 실행해야 한다.
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"));
        SpringApplication.run(BodyTalkApplication.class, args);
    }
}
