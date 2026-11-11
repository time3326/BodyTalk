package com.smhrd.repository;

import com.smhrd.entity.CustomerInquiry;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** customer_inquiry(고객센터 문의) 테이블을 읽고 쓰는 창구 */
public interface CustomerInquiryRepository extends JpaRepository<CustomerInquiry, Long> {

    /** 회원이 쓴 문의, 최신순 (작성 회원·답변 관리자를 한 번에 가져옴) */
    @EntityGraph(attributePaths = {"member", "answeredBy"})
    List<CustomerInquiry> findByMember_MemberIdOrderByCreatedAtDesc(String memberId);

    /** 전체 문의, 최신순 (관리자 화면) */
    @EntityGraph(attributePaths = {"member", "answeredBy"})
    List<CustomerInquiry> findAllByOrderByCreatedAtDesc();

    /** 문의 1건 */
    @EntityGraph(attributePaths = {"member", "answeredBy"})
    Optional<CustomerInquiry> findByInquiryId(Long inquiryId);
}
