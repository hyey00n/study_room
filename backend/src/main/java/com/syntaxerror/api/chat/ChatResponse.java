package com.syntaxerror.api.chat;

import java.util.List;

/** 챗봇의 답: 말(reply)과 추천 노트 목록(results). 추천할 노트가 없으면 results 는 빈 목록. */
public record ChatResponse(String reply, List<ChatResult> results) {

    static ChatResponse textOnly(String reply) {
        return new ChatResponse(reply, List.of());
    }
}
