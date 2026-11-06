package com.bodytalk.dto;

import java.util.ArrayList;
import java.util.List;

/** 사진 분석으로 찾은 음식 1개 (FastAPI 결과 → 확인 후 meal_log 저장) */
public class FoodDto {
    public String name;
    public String amount;            // 1공기, 1인분 …
    public Integer kcal;
    public boolean uncertain;        // 인식이 불확실하면 true
    public List<String> candidates = new ArrayList<>();
    public Double x, y;              // 사진 위 표시 위치 (0~100 %)
}
