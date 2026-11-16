package com.smhrd.service;

/** AI 서버(FastAPI) 호출이 실패했을 때 (연결 안 됨, 인증 실패, 502 등) */
public class AiServerException extends RuntimeException {
    public AiServerException(String message) { super(message); }
    public AiServerException(String message, Throwable cause) { super(message, cause); }
}
