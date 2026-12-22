package com.syntaxerror.api.post;

import java.time.LocalDate;
import java.util.List;

public record PostDetailResponse(
        Long id,
        String title,
        String category,
        List<String> tags,
        String content,
        LocalDate writtenOn,
        boolean published) {

    static PostDetailResponse from(Post post) {
        List<String> tagNames = post.getTags().stream().map(Tag::getName).sorted().toList();
        return new PostDetailResponse(
                post.getId(),
                post.getTitle(),
                post.getCategory().getName(),
                tagNames,
                post.getContentMd(),
                post.getWrittenOn(),
                post.isPublished());
    }
}
