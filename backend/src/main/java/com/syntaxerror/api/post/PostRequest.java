package com.syntaxerror.api.post;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record PostRequest(
        @NotBlank @Size(max = 255) String title,
        @NotNull Long categoryId,
        List<@NotBlank @Size(max = 100) String> tags,
        @NotBlank String content,
        @NotNull LocalDate writtenOn,
        Boolean published) { // 비어 있으면: 새 글은 공개, 고치는 글은 지금 상태 유지
}
