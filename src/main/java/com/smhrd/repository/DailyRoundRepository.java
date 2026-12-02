package com.smhrd.repository;

import com.smhrd.entity.DailyRound;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** 12/2 daily_round(데일리 도장판 한 판)을 읽고 쓰는 창구 */
public interface DailyRoundRepository extends JpaRepository<DailyRound, Long> {

    /** 회원의 판 전부, 시작일 순 */
    List<DailyRound> findByMember_MemberIdOrderByStartDateAsc(String memberId);
}
