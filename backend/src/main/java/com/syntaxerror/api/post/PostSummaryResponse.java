package com.syntaxerror.api.post;

import java.time.LocalDate;

public record PostSummaryResponse(Long id, String title, String category, LocalDate writtenOn, boolean published) {

    static PostSummaryResponse from(Post post) {
        return new PostSummaryResponse(
                post.getId(), post.getTitle(), post.getCategory().getName(), post.getWrittenOn(), post.isPublished());
    }
}
