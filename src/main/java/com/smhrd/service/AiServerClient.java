package com.smhrd.service;

import com.smhrd.dto.AiChatDto;
import com.smhrd.dto.AiRecommendDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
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
        factory.setReadTimeout(Duration.ofSeconds(90));   // GPT 호출 + 재시도를 기다리는 시간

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
