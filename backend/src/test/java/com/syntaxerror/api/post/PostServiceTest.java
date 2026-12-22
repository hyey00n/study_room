package com.syntaxerror.api.post;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

class PostServiceTest {

    private final PostRepository postRepository = mock(PostRepository.class);
    private final CategoryRepository categoryRepository = mock(CategoryRepository.class);
    private final PostService postService = new PostService(postRepository, categoryRepository);

    private static Post privatePost() {
        Post post = new Post(new Category("인증", 1), "비공개 글", null, "내용", LocalDate.of(2026, 12, 1));
        post.changeVisibility(false);
        return post;
    }

    @Test
    void 사용자_화면에서_비공개_글을_열면_없는_글로_처리한다() {
        when(postRepository.findPublicDetailById(1L)).thenReturn(Optional.empty());

        assertThrows(PostNotFoundException.class, () -> postService.get(1L));
    }

    @Test
    void 사용자_목록은_공개_글만_조회한다() {
        Post publicPost = new Post(new Category("인증", 1), "공개 글", null, "내용", LocalDate.of(2026, 12, 1));
        when(postRepository.findByPublishedTrue(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(publicPost)));

        PageResponse<PostSummaryResponse> result = postService.list(null, 0, 20);

        assertEquals(1, result.content().size());
        verify(postRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    void 관리자는_비공개_글도_열_수_있다() {
        when(postRepository.findDetailById(1L)).thenReturn(Optional.of(privatePost()));

        PostDetailResponse response = postService.adminGet(1L);

        assertEquals("비공개 글", response.title());
        assertFalse(response.published());
    }

    @Test
    void 관리자_목록에는_비공개_글도_나온다() {
        when(postRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(privatePost())));

        PageResponse<PostSummaryResponse> result = postService.adminList(0, 30);

        assertEquals(1, result.content().size());
        assertFalse(result.content().get(0).published());
    }
}
