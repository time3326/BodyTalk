package com.smhrd.repository;

import com.smhrd.entity.ConsentHistory;
import org.springframework.data.jpa.repository.JpaRepository;

/** consent_history(약관·민감정보 동의 기록) 테이블을 읽고 쓰는 창구 */
public interface ConsentHistoryRepository extends JpaRepository<ConsentHistory, Long> {

    /** 회원의 특정 동의(예: SENSITIVE) 중 철회하지 않은 가장 최근 1건 */
    java.util.Optional<ConsentHistory> findFirstByMember_MemberIdAndConsentTypeAndWithdrawnAtIsNullOrderByAgreedAtDesc(
            String memberId, String consentType);
}
