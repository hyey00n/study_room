package com.syntaxerror.api.chat;

/** 챗봇이 추천하는 노트 하나. (화면에서 링크로 보여줘요) */
public record ChatResult(Long id, String title, String category, String snippet) {
}
