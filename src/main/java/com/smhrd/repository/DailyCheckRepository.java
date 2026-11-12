package com.smhrd.repository;

import com.smhrd.entity.DailyCheck;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** daily_check(데일리 기록 챌린지 인증) 테이블을 읽고 쓰는 창구 */
public interface DailyCheckRepository extends JpaRepository<DailyCheck, Long> {

    /** 회원의 인증 전부, 날짜 순 (연속·최장·누적 계산용. 하루 1줄이라 많아도 수백 줄) */
    List<DailyCheck> findByMember_MemberIdOrderByCheckDateAsc(String memberId);

    /** 그날 인증했는지 */
    Optional<DailyCheck> findByMember_MemberIdAndCheckDate(String memberId, LocalDate checkDate);
}
