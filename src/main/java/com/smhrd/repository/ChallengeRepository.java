package com.smhrd.repository;

import com.smhrd.entity.Challenge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

/** challenge(운영자가 여는 챌린지) 테이블을 읽고 쓰는 창구 */
public interface ChallengeRepository extends JpaRepository<Challenge, Long> {

    /** 아직 끝나지 않은 챌린지, 시작일 순 (목록의 '참여할 수 있는 챌린지') */
    List<Challenge> findByEndDateGreaterThanEqualOrderByStartDateAsc(LocalDate today);
}
