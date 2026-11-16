package com.smhrd.repository;

import com.smhrd.entity.MemberPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** member_preference(못 먹는 음식·못 하는 운동 등 코칭 제약) 테이블을 읽고 쓰는 창구 */
public interface MemberPreferenceRepository extends JpaRepository<MemberPreference, Long> {

    /** 회원의 특정 구분(AVOID_FOOD / AVOID_EXERCISE) 항목, 저장한 순서대로 */
    List<MemberPreference> findByMember_MemberIdAndPrefTypeOrderByPrefIdAsc(String memberId, String prefType);

    /** 같은 항목이 이미 있는지 */
    boolean existsByMember_MemberIdAndPrefTypeAndItemName(String memberId, String prefType, String itemName);

    /** 항목 삭제 (서비스의 @Transactional 안에서 부른다) */
    long deleteByMember_MemberIdAndPrefTypeAndItemName(String memberId, String prefType, String itemName);
}
