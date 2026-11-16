package com.smhrd.repository;

import com.smhrd.entity.ExerciseDb;
import org.springframework.data.jpa.repository.JpaRepository;

/** exercise_db(기본 운동 목록) 테이블을 읽는 창구 */
public interface ExerciseDbRepository extends JpaRepository<ExerciseDb, Integer> {
}