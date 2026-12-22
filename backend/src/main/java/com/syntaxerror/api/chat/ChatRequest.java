package com.syntaxerror.api.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 챗봇에게 보내는 질문. 너무 긴 글은 받지 않아요. */
public record ChatRequest(@NotBlank @Size(max = 200) String message) {
}
