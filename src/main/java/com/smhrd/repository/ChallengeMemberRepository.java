package com.smhrd.repository;

import com.smhrd.entity.ChallengeMember;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** challenge_member(챌린지 참여) 테이블을 읽고 쓰는 창구 */
public interface ChallengeMemberRepository extends JpaRepository<ChallengeMember, Long> {

    /** 회원이 참여한 챌린지 전부 (챌린지 정보까지 한 번에) */
    @EntityGraph(attributePaths = {"challenge"})
    List<ChallengeMember> findByMember_MemberId(String memberId);
    List<ChallengeMember> findByChallenge_ChallengeId(Long challengeId);   // 12/1 숨기기

    /** 회원이 이 챌린지에 참여했는지 (챌린지+회원은 1건뿐) */
    Optional<ChallengeMember> findByChallenge_ChallengeIdAndMember_MemberId(Long challengeId, String memberId);

    /** 참여 인원 (그만둔 사람 빼고) */
    long countByChallenge_ChallengeIdAndStatusNot(Long challengeId, String status);

    /** 11/17 관리자 챌린지 삭제 때 참여 기록도 함께 지움 */
    void deleteByChallenge_ChallengeId(Long challengeId);

    /** 참여 중인 회원 아이디 (그만둔 사람 빼고) · 참여자 현황 계산용 */
    @Query("select cm.member.memberId from ChallengeMember cm "
         + "where cm.challenge.challengeId = :challengeId and cm.status <> 'QUIT'")
    List<String> findActiveMemberIds(@Param("challengeId") Long challengeId);
}
