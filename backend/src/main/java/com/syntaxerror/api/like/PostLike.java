package com.syntaxerror.api.like;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 하트 하나. "어떤 글(postId)에 어떤 방문자(visitorId)가 눌렀는지"만 저장한다. 개인정보는 없다. */
@Entity
@Table(name = "post_likes")
public class PostLike {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "post_id", nullable = false)
    private Long postId;

    @Column(name = "visitor_id", nullable = false, length = 36)
    private String visitorId;

    protected PostLike() {
    }

    public PostLike(Long postId, String visitorId) {
        this.postId = postId;
        this.visitorId = visitorId;
    }
}
