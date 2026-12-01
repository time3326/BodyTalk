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

    /**
     * 12/01 사진 음식 인식용: 음식 DB 전체에서 번호·이름·분류만 읽는다 (AI 서버에 보낼 목록).
     * 영양 값·출처 같은 긴 칸은 읽지 않아서 가볍다. 메서드 이름의 findAllBy 는 '조건 없이 전부'라는 뜻.
     */
    List<FoodBrief> findAllBy();

    /** 12/01 식약처 음식에 연결할 1회 제공량: 같은 음식 분류(food_category)의 음식들 */
    List<FoodDb> findByFoodCategory(String foodCategory);

    /** findAllBy 가 돌려주는 모양 (칸 이름은 FoodDb 엔티티 필드 이름과 같아야 함) */
    interface FoodBrief {
        Integer getFoodId();
        String getFoodName();
        String getFoodCategory();
    }
}
