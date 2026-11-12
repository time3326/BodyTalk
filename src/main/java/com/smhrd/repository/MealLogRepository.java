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
    @Query("select m.member.memberId, m.logDate, m.createdAt from MealLog m "
         + "where m.member.memberId in :ids and m.logDate between :from and :to")
    List<Object[]> findDays(@Param("ids") Collection<String> memberIds,
                            @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 데일리 챌린지: 그날 식단 기록의 끼니 종류 (아침·점심·저녁·간식, 중복 없이) */
    @Query("select distinct m.mealType from MealLog m where m.member.memberId = :id and m.logDate = :day")
    List<String> findMealTypes(@Param("id") String memberId, @Param("day") LocalDate day);
}
