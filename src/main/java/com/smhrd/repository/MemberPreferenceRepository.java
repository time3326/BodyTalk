package com.smhrd.repository;

import com.smhrd.entity.MemberPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/** member_preference(못 먹는 음식·못 하는 운동 등 코칭 제약) 테이블을 읽고 쓰는 창구 */
public interface MemberPreferenceRepository extends JpaRepository<MemberPreference, Long> {

    /** 회원의 특정 구분(AVOID_FOOD / AVOID_EXERCISE) 항목, 저장한 순서대로 */
    List<MemberPreference> findByMember_MemberIdAndPrefTypeOrderByPrefIdAsc(String memberId, String prefType);

    /** 같은 항목이 이미 있는지 */
    boolean existsByMember_MemberIdAndPrefTypeAndItemName(String memberId, String prefType, String itemName);

    /** 오늘만 제외한 항목 (TODAY_NO_FOOD / TODAY_NO_EXERCISE, 그 날짜의 것만) */
    List<MemberPreference> findByMember_MemberIdAndPrefTypeAndPrefDateOrderByPrefIdAsc(
            String memberId, String prefType, LocalDate prefDate);

    /** 오늘만 제외한 같은 항목이 이미 있는지 */
    boolean existsByMember_MemberIdAndPrefTypeAndItemNameAndPrefDate(
            String memberId, String prefType, String itemName, LocalDate prefDate);

    /** 지난 날짜의 '오늘만 제외' 항목 정리 (서비스의 @Transactional 안에서 부른다) */
    long deleteByMember_MemberIdAndPrefTypeInAndPrefDateBefore(
            String memberId, Collection<String> prefTypes, LocalDate before);

    /** 항목 삭제 (서비스의 @Transactional 안에서 부른다) */
    long deleteByMember_MemberIdAndPrefTypeAndItemName(String memberId, String prefType, String itemName);
}
