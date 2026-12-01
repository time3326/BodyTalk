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
    @Query("select e.member.memberId, e.logDate, e.createdAt, e.durationMin from ExerciseLog e "
         + "where e.member.memberId in :ids and e.logDate between :from and :to")
    List<Object[]> findDays(@Param("ids") Collection<String> memberIds,
                            @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 데일리 챌린지: 그날 운동 기록 건수 */
    long countByMember_MemberIdAndLogDate(String memberId, LocalDate logDate);

    /** 데일리 챌린지: 그날 운동 시간(분) 합. 시간 안 적은 기록은 0으로 셈 */
    @Query("select coalesce(sum(e.durationMin), 0) from ExerciseLog e where e.member.memberId = :id and e.logDate = :day")
    Long sumMinutes(@Param("id") String memberId, @Param("day") LocalDate day);

    /** 운동 기록 화면 '오늘 한 운동': 그날 운동 기록, 저장한 순서대로 */
    List<ExerciseLog> findByMember_MemberIdAndLogDateOrderByLogIdAsc(String memberId, LocalDate logDate);

    /** 운동 기록 화면 '오늘 한 운동' 삭제: 본인 기록만 지운다. 지운 건수 */
    long deleteByLogIdAndMember_MemberId(Long logId, String memberId);

    /** AI 추천용: 기간 안 운동 기록 (날짜 오름차순) */
    List<ExerciseLog> findByMember_MemberIdAndLogDateBetweenOrderByLogDateAsc(String memberId, LocalDate from, LocalDate to);
}
