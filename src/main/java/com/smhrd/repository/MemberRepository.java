package com.smhrd.repository;

import com.smhrd.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * member 테이블을 읽고 쓰는 창구.
 * JpaRepository가 save, findById, existsById 같은 기본 기능을 자동으로 만들어 준다.
 * <Member, String> = 다루는 엔티티, 기본키(member_id) 타입
 */
public interface MemberRepository extends JpaRepository<Member, String> {

    /** 같은 닉네임이 이미 있는지 (메서드 이름만으로 SQL이 만들어짐) */
    boolean existsByNickname(String nickname);
}
