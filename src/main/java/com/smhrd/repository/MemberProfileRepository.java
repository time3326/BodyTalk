package com.smhrd.repository;

import com.smhrd.entity.MemberProfile;
import org.springframework.data.jpa.repository.JpaRepository;

/** member_profile(생활 패턴) 테이블을 읽고 쓰는 창구. 회원 1명당 1행, 키는 member_id */
public interface MemberProfileRepository extends JpaRepository<MemberProfile, String> {
}
