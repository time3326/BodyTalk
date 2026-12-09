package com.smhrd.repository;

import com.smhrd.entity.ChatbotLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** chatbot_log(AI 코치 대화) 테이블을 읽고 쓰는 창구 */
public interface ChatbotLogRepository extends JpaRepository<ChatbotLog, Long> {

    /** 기간 안 대화, 오래된 순 (오늘 대화 / 최근 대화 맥락) */
    List<ChatbotLog> findByMember_MemberIdAndCreatedAtBetweenOrderByChatIdAsc(
            String memberId, LocalDateTime from, LocalDateTime to);

    /** 기간 안 질문 수 (하루 질문 제한) */
    long countByMember_MemberIdAndCreatedAtBetween(String memberId, LocalDateTime from, LocalDateTime to);

    /** 내 대화 1건 (확인 버튼을 누른 사람이 그 대화의 주인인지 같이 확인) */
    Optional<ChatbotLog> findByChatIdAndMember_MemberId(Long chatId, String memberId);

    /** 기간 이후 최근 대화 10건, 최신순 (코치 대화 맥락용) */
    List<ChatbotLog> findTop10ByMember_MemberIdAndCreatedAtAfterOrderByChatIdDesc(
            String memberId, LocalDateTime after);

    /** 가장 최근 대화 1건 */
    Optional<ChatbotLog> findFirstByMember_MemberIdOrderByChatIdDesc(String memberId);
}
