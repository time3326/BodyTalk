package com.smhrd.repository;

import com.smhrd.entity.ExerciseLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/** exercise_log(운동 기록) 테이블을 읽고 쓰는 창구 */
public interface ExerciseLogRepository extends JpaRepository<ExerciseLog, Long> {

    /** 챌린지 인증용: 회원들의 운동 기록 [회원 아이디, 운동일, 저장 시각] (기간 안) */
    @Query("select e.member.memberId, e.logDate, e.createdAt from ExerciseLog e "
         + "where e.member.memberId in :ids and e.logDate between :from and :to")
    List<Object[]> findDays(@Param("ids") Collection<String> memberIds,
                            @Param("from") LocalDate from, @Param("to") LocalDate to);
}
