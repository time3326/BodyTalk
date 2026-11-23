package com.smhrd.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 체성분 캡처 사진 → 수치 읽기 (스프링 → AI 서버 /ocr/body).
 * 하는 일: 사진 형식·크기 확인 → AI 서버 호출 → 화면(body.jsp) 입력칸 이름으로 바꿔서 돌려주기.
 * DB에는 저장하지 않는다. 사용자가 화면에서 확인·수정한 뒤 /record/body/save 로 저장한다.
 * BMI는 사진에 있으면 읽고, 없으면 화면이 체중÷키²로 계산한다. 체지방률은 읽지 않는다 (화면이 체지방량÷체중으로 계산).
 */
@Service
public class BodyOcrService {

    private static final Set<String> TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_BYTES = 10L * 1024 * 1024;   // AI 서버(VISION_MAX_IMAGE_BYTES)와 같게

    private final AiServerClient ai;

    public BodyOcrService(AiServerClient ai) {
        this.ai = ai;
    }

    /**
     * 화면에 채울 값: weight, skeletalMuscle, bodyFatMass, bmr, inputDate(없으면 null), warnings(문장 목록).
     * 사진이 잘못됐으면 IllegalArgumentException(화면에 보여 줄 문장), AI 서버 문제면 AiServerException
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> read(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("사진을 골라 주세요");
        String type = file.getContentType();
        if (type == null || !TYPES.contains(type)) throw new IllegalArgumentException("JPG, PNG, WEBP 사진만 올릴 수 있어요");
        if (file.getSize() > MAX_BYTES) throw new IllegalArgumentException("사진은 10MB 이하로 올려 주세요");

        Map<String, Object> res;
        try {
            res = ai.ocrBody(file.getBytes(), "body.jpg", type);   // 원본 파일 이름은 AI 서버로 보내지 않음
        } catch (IOException e) {
            throw new AiServerException("사진을 읽지 못했어요", e);
        }

        Object fieldsObj = res.get("fields");
        Map<String, Object> f = fieldsObj instanceof Map ? (Map<String, Object>) fieldsObj : Map.of();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("weight", f.get("weight"));
        out.put("skeletalMuscle", f.get("skeletal_muscle_mass"));
        out.put("bodyFatMass", f.get("body_fat_mass"));
        out.put("bmr", f.get("basal_metabolic_rate"));
        out.put("bmi", f.get("bmi"));   // 사진에 없으면 null → 화면이 키로 계산
        out.put("inputDate", validDate(f.get("input_date")));
        Object w = res.get("warnings");
        out.put("warnings", w instanceof List ? w : List.of());
        return out;
    }

    /** 결과지의 검사일: 형식이 맞고 오늘 이후가 아니면 그 값, 아니면 null (화면의 측정일은 그대로 둠) */
    private static String validDate(Object v) {
        if (!(v instanceof String s) || s.isBlank()) return null;
        try {
            LocalDate d = LocalDate.parse(s.trim());
            return d.isAfter(LocalDate.now()) || d.getYear() < 2000 ? null : d.toString();
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
