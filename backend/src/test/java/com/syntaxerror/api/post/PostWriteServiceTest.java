package com.syntaxerror.api.post;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PostWriteServiceTest {

    private final PostRepository postRepository = mock(PostRepository.class);
    private final CategoryRepository categoryRepository = mock(CategoryRepository.class);
    private final TagRepository tagRepository = mock(TagRepository.class);
    private final PostWriteService writeService =
            new PostWriteService(postRepository, categoryRepository, tagRepository);

    private static final Category AUTH = new Category("인증", 1);
    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    private static PostRequest request(Boolean published) {
        return new PostRequest("제목", 1L, List.of(), "내용", DAY, published);
    }

    @Test
    void 공개_여부를_안_정하면_새_글은_공개로_저장한다() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(AUTH));

        assertTrue(writeService.create(request(null)).published());
    }

    @Test
    void 비공개로_체크하면_비공개로_저장한다() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(AUTH));

        assertFalse(writeService.create(request(false)).published());
    }

    @Test
    void 고칠_때_공개_여부를_안_정하면_지금_상태를_그대로_둔다() {
        Post existing = new Post(AUTH, "옛 제목", null, "옛 내용", DAY);
        existing.changeVisibility(false);
        when(postRepository.findDetailById(5L)).thenReturn(Optional.of(existing));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(AUTH));

        assertFalse(writeService.update(5L, request(null)).published());
    }

    @Test
    void 비공개_글을_공개로_바꿀_수_있다() {
        Post existing = new Post(AUTH, "옛 제목", null, "옛 내용", DAY);
        existing.changeVisibility(false);
        when(postRepository.findDetailById(5L)).thenReturn(Optional.of(existing));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(AUTH));

        assertTrue(writeService.update(5L, request(true)).published());
    }
}
