package com.smhrd.repository;

import com.smhrd.entity.ExerciseDb;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** exercise_db(기본 운동 목록 · MET) 테이블을 읽는 창구 */
public interface ExerciseDbRepository extends JpaRepository<ExerciseDb, Integer> {

    /** 운동 기록 화면 목록: 분류 → 이름 순 */
    List<ExerciseDb> findAllByOrderByCategoryAscExerciseNameAsc();
}
