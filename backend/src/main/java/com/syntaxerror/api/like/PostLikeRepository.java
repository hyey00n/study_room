package com.syntaxerror.api.like;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    /** 이 글의 하트 개수 */
    long countByPostId(Long postId);

    /** 이 방문자가 이미 하트를 눌렀는지 */
    boolean existsByPostIdAndVisitorId(Long postId, String visitorId);

    /** 이 방문자의 하트를 취소한다. */
    void deleteByPostIdAndVisitorId(Long postId, String visitorId);
}
