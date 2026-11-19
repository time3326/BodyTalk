package com.smhrd.repository;

import com.smhrd.entity.FoodDb;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** food_db(음식 영양정보) 테이블을 읽는 창구 */
public interface FoodDbRepository extends JpaRepository<FoodDb, Integer> {

    /** 다이어트약 복용자용: 피해야 할 음식(avoid_for_diet_drug = 1)을 뺀 음식 */
    List<FoodDb> findByAvoidForDietDrugFalse();

    /** 음식 이름 검색: 이름에 검색어가 들어 있는 음식 (식단 사진 올리기 화면의 검색칸) */
    List<FoodDb> findTop30ByFoodNameContaining(String keyword);
}