package com.smhrd.repository;

import com.smhrd.entity.Coaching;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

/** coaching(AI 코칭 기록) 테이블을 읽고 쓰는 창구 */
public interface CoachingRepository extends JpaRepository<Coaching, Long> {

    /** 그날 가장 최근 코칭 1건 */
    Optional<Coaching> findFirstByMember_MemberIdAndCoachingTypeAndCoachingDateOrderByCoachingIdDesc(
            String memberId, String coachingType, LocalDate coachingDate);

    /** 날짜와 상관없이 가장 최근 코칭 1건 (홈 화면: 체성분을 입력할 때 만든 최신 추천) */
    Optional<Coaching> findFirstByMember_MemberIdAndCoachingTypeOrderByCoachingIdDesc(
            String memberId, String coachingType);
}
