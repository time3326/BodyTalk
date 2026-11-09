package com.smhrd.repository;

import com.smhrd.entity.BodyComposition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** body_composition(체성분 기록) 테이블을 읽고 쓰는 창구 */
public interface BodyCompositionRepository extends JpaRepository<BodyComposition, Long> {

    /** 회원의 체성분 기록, 최신 측정일부터 */
    List<BodyComposition> findByMember_MemberIdOrderByInputDateDesc(String memberId);

    /** 회원의 가장 최근 체성분 1건 (목표의 시작 체중으로 씀) */
    Optional<BodyComposition> findFirstByMember_MemberIdOrderByInputDateDesc(String memberId);

    /** 같은 날 기록이 이미 있는지 (회원+측정일은 하루 1건) */
    Optional<BodyComposition> findByMember_MemberIdAndInputDate(String memberId, LocalDate inputDate);
}
