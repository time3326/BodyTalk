package com.smhrd.repository;

import com.smhrd.entity.MemberGoal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** member_goal(회원 목표) 테이블을 읽고 쓰는 창구 */
public interface MemberGoalRepository extends JpaRepository<MemberGoal, Long> {

    /** 회원의 특정 상태 목표들 (예: 진행 중 IN_PROGRESS) */
    List<MemberGoal> findByMember_MemberIdAndGoalStatus(String memberId, String goalStatus);
}
