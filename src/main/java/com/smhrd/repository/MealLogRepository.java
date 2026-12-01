package com.smhrd.repository;

import com.smhrd.entity.MealLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/** meal_log(식단 기록) 테이블을 읽고 쓰는 창구 */
public interface MealLogRepository extends JpaRepository<MealLog, Long> {

    /**
     * 챌린지 인증용: 회원들의 식단 기록 [회원 아이디, 식사일, 저장 시각] (기간 안)
     * 저장 시각으로 '지난 날짜에 넣은 기록'을 거르는 건 ChallengeService에서 한다.
     */
    @Query("select m.member.memberId, m.logDate, m.createdAt, m.mealType from MealLog m "
         + "where m.member.memberId in :ids and m.logDate between :from and :to")
    List<Object[]> findDays(@Param("ids") Collection<String> memberIds,
                            @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 데일리 챌린지: 그날 식단 기록의 끼니 종류 (아침·점심·저녁·간식, 중복 없이) */
    @Query("select distinct m.mealType from MealLog m where m.member.memberId = :id and m.logDate = :day")
    List<String> findMealTypes(@Param("id") String memberId, @Param("day") LocalDate day);

    /** 데일리 챌린지 판정: 기간 안 식단 [식사일, 끼니 종류, 칼로리, 저장 시각] (칼로리 NULL은 0으로 셈) */
    @Query("select m.logDate, m.mealType, m.calories, m.createdAt from MealLog m "
         + "where m.member.memberId = :id and m.logDate between :from and :to")
    List<Object[]> findKcalRows(@Param("id") String memberId,
                                @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 홈·식단 화면 '오늘 먹은 것': 그날 식단 기록, 저장한 순서대로 */
    List<MealLog> findByMember_MemberIdAndLogDateOrderByLogIdAsc(String memberId, LocalDate logDate);

    /** AI 추천용: 기간 안 식단 기록 (날짜 오름차순) */
    List<MealLog> findByMember_MemberIdAndLogDateBetweenOrderByLogDateAsc(String memberId, LocalDate from, LocalDate to);
}
