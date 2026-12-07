package com.smhrd.service;

import com.smhrd.dto.AiChatDto;
import com.smhrd.dto.AiRecommendDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

/**
 * AI 서버(FastAPI) 호출 담당. 주소·키는 application.properties의 ai.server.url / ai.server.key.
 * ai.server.key가 있으면 모든 요청에 X-Internal-Key 헤더로 보낸다 (FastAPI의 INTERNAL_API_KEY와 같아야 함).
 */
@Component
public class AiServerClient {

    private final RestClient client;

    public AiServerClient(@Value("${ai.server.url:http://127.0.0.1:8000}") String baseUrl,
                          @Value("${ai.server.key:}") String key) {
        // HTTP/1.1로 고정: 자바 기본값(HTTP/2 업그레이드 시도)이 uvicorn과 안 맞는 경우가 있어서
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(150));   // GPT 호출 + 재시도를 기다리는 시간 (큰 추론 모델은 느려서 90초→150초)

        RestClient.Builder builder = RestClient.builder().baseUrl(baseUrl).requestFactory(factory);
        if (key != null && !key.isBlank()) builder.defaultHeader("X-Internal-Key", key);
        this.client = builder.build();
    }

    /** POST /recommend. request는 FastAPI RecommendRequest 형식(키 이름은 snake_case) */
    public AiRecommendDto recommend(Map<String, Object> request) {
        return post("/recommend", request, AiRecommendDto.class);
    }

    /** POST /chat (AI 코치 챗봇). request는 FastAPI ChatRequest 형식(message, history, member, goal, body, avoid_foods, avoid_exercises) */
    public AiChatDto chat(Map<String, Object> request) {
        return post("/chat", request, AiChatDto.class);
    }

    /**
     * POST /ocr/body (체성분 캡처 사진 → 수치). multipart로 보내고 {fields, missing, warnings, needs_review}를 받는다.
     * 사진이 체성분 결과지가 아니면(AI 서버 400) IllegalArgumentException(화면에 보여 줄 문장), 그 밖의 문제는 AiServerException
     */
    public Map<String, Object> ocrBody(byte[] bytes, String filename, String contentType) {
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.parseMediaType(contentType));
        parts.add("file", new HttpEntity<>(new ByteArrayResource(bytes) {
            @Override public String getFilename() { return filename; }
        }, partHeaders));
        try {
            Map<String, Object> res = client.post()
                    .uri("/ocr/body")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(parts)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            if (res == null) throw new AiServerException("AI 서버 응답이 비어 있어요");
            return res;
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 400) {   // 체성분 사진이 아님 등: FastAPI가 {"detail": "..."}로 이유를 줌
                throw new IllegalArgumentException(detailOf(e.getResponseBodyAsString()));
            }
            throw new AiServerException("AI 서버 오류 (" + e.getStatusCode().value() + "): "
                    + e.getResponseBodyAsString(), e);
        } catch (ResourceAccessException e) {
            throw new AiServerException("AI 서버에 연결할 수 없어요. 서버가 켜져 있는지, 주소가 맞는지 확인해 주세요", e);
        }
    }

    /**
     * 12/01 POST /recognize/food (음식 사진 → 음식 DB의 음식). multipart: file(사진) + foods(음식 DB 목록 JSON 문자열).
     * 받는 값: {foods: [{name, seen_name, food_id, status(matched/candidates/unmatched), confidence, category, candidates}], needs_review}
     * 음식 사진이 아니면(AI 서버 400) IllegalArgumentException(화면에 보여 줄 문장), 그 밖의 문제는 AiServerException
     */
    public Map<String, Object> recognizeFood(byte[] bytes, String filename, String contentType, String foodsJson) {
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.parseMediaType(contentType));
        parts.add("file", new HttpEntity<>(new ByteArrayResource(bytes) {
            @Override public String getFilename() { return filename; }
        }, partHeaders));
        parts.add("foods", foodsJson);
        try {
            Map<String, Object> res = client.post()
                    .uri("/recognize/food")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(parts)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            if (res == null) throw new AiServerException("AI 서버 응답이 비어 있어요");
            return res;
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 400) {   // 음식 사진이 아님 등: FastAPI가 {"detail": "..."}로 이유를 줌
                throw new IllegalArgumentException(detailOf(e.getResponseBodyAsString()));
            }
            throw new AiServerException("AI 서버 오류 (" + e.getStatusCode().value() + "): "
                    + e.getResponseBodyAsString(), e);
        } catch (ResourceAccessException e) {
            throw new AiServerException("AI 서버에 연결할 수 없어요. 서버가 켜져 있는지, 주소가 맞는지 확인해 주세요", e);
        }
    }

    /** FastAPI 오류 본문 {"detail": "..."} 에서 문장만 꺼내기. 못 꺼내면 기본 문장 */
    private static final java.util.regex.Pattern DETAIL =
            java.util.regex.Pattern.compile("\"detail\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private static String detailOf(String body) {
        if (body != null) {
            java.util.regex.Matcher m = DETAIL.matcher(body);
            if (m.find()) {
                String d = m.group(1).replace("\\\"", "\"").replace("\\\\", "\\").trim();
                if (!d.isEmpty()) return d;
            }
        }
        return "사진을 읽을 수 없어요. 결과가 잘 보이는 사진으로 다시 올려 주세요";
    }

    private <T> T post(String path, Map<String, Object> request, Class<T> type) {
        try {
            T res = client.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(type);
            if (res == null) throw new AiServerException("AI 서버 응답이 비어 있어요");
            return res;
        } catch (RestClientResponseException e) {   // 401, 422, 502 등
            throw new AiServerException("AI 서버 오류 (" + e.getStatusCode().value() + "): "
                    + e.getResponseBodyAsString(), e);
        } catch (ResourceAccessException e) {       // 서버 꺼짐, 주소 틀림, 시간 초과
            throw new AiServerException("AI 서버에 연결할 수 없어요. 서버가 켜져 있는지, 주소가 맞는지 확인해 주세요", e);
        }
    }
}