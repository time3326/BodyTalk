package com.smhrd.repository;

import com.smhrd.entity.ChallengeComment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** challenge_comment(챌린지 한마디) 테이블을 읽고 쓰는 창구 */
public interface ChallengeCommentRepository extends JpaRepository<ChallengeComment, Long> {

    /** 최근 한마디 30개, 최신순 (작성 회원까지 한 번에) */
    @EntityGraph(attributePaths = {"member"})
    List<ChallengeComment> findTop30ByChallenge_ChallengeIdOrderByCreatedAtDesc(Long challengeId);

    /** 보이는 한마디 개수 */
    long countByChallenge_ChallengeIdAndHiddenFalse(Long challengeId);
}
