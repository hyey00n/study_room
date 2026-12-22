package com.syntaxerror.api.like;

/** 하트 상태: 전체 개수(count)와 "내가 눌렀는지"(liked). */
public record LikeResponse(long count, boolean liked) {
}
