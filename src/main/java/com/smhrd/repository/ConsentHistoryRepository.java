package com.smhrd.repository;

import com.smhrd.entity.ConsentHistory;
import org.springframework.data.jpa.repository.JpaRepository;

/** consent_history(약관·민감정보 동의 기록) 테이블을 읽고 쓰는 창구 */
public interface ConsentHistoryRepository extends JpaRepository<ConsentHistory, Long> {
}
