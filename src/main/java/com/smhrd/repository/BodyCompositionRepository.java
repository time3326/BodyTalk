package com.smhrd.repository;

import com.smhrd.entity.BodyComposition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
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

    // ---------- 챌린지 (11/12 추가) ----------

    /** 챌린지 인증용: 회원들의 체성분 기록 [회원 아이디, 측정일, 저장 시각] (기간 안) */
    @Query("select b.member.memberId, b.inputDate, b.createdAt from BodyComposition b "
         + "where b.member.memberId in :ids and b.inputDate between :from and :to")
    List<Object[]> findDays(@Param("ids") Collection<String> memberIds,
                            @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 달성 카드: 챌린지 시작일 당일이나 그 전의 마지막 측정 */
    Optional<BodyComposition> findFirstByMember_MemberIdAndInputDateLessThanEqualOrderByInputDateDesc(String memberId, LocalDate date);

    /** 달성 카드: 기간 안(시작 다음 날 ~ 종료 후 7일)의 마지막 측정 */
    Optional<BodyComposition> findFirstByMember_MemberIdAndInputDateBetweenOrderByInputDateDesc(String memberId, LocalDate from, LocalDate to);
}
