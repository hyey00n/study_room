package com.syntaxerror.api.like;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.syntaxerror.api.post.PostNotFoundException;
import com.syntaxerror.api.post.PostRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class LikeServiceTest {

    private static final String VISITOR = "3f2b8c1e-aaaa-4bbb-8ccc-123456789abc";

    private final PostLikeRepository likeRepository = mock(PostLikeRepository.class);
    private final PostRepository postRepository = mock(PostRepository.class);
    private final LikeService likeService = new LikeService(likeRepository, postRepository);

    @Test
    void 처음_누르면_하트가_저장되고_개수가_늘어난다() {
        when(postRepository.existsByIdAndPublishedTrue(1L)).thenReturn(true);
        when(likeRepository.existsByPostIdAndVisitorId(1L, VISITOR)).thenReturn(false, true);
        when(likeRepository.countByPostId(1L)).thenReturn(1L);

        LikeResponse response = likeService.like(1L, VISITOR);

        verify(likeRepository).saveAndFlush(any(PostLike.class));
        assertEquals(1L, response.count());
        assertTrue(response.liked());
    }

    @Test
    void 이미_눌렀으면_또_저장하지_않는다() {
        when(postRepository.existsByIdAndPublishedTrue(1L)).thenReturn(true);
        when(likeRepository.existsByPostIdAndVisitorId(1L, VISITOR)).thenReturn(true);
        when(likeRepository.countByPostId(1L)).thenReturn(3L);

        likeService.like(1L, VISITOR);

        verify(likeRepository, never()).saveAndFlush(any(PostLike.class));
    }

    @Test
    void 취소하면_내_하트를_지운다() {
        when(postRepository.existsByIdAndPublishedTrue(1L)).thenReturn(true);

        likeService.unlike(1L, VISITOR);

        verify(likeRepository).deleteByPostIdAndVisitorId(1L, VISITOR);
    }

    @Test
    void 없는_글이면_404용_예외를_던진다() {
        when(postRepository.existsByIdAndPublishedTrue(99L)).thenReturn(false);

        assertThrows(PostNotFoundException.class, () -> likeService.like(99L, VISITOR));
    }

    @Test
    void 방문자_번호_형식이_이상하면_400용_예외를_던진다() {
        assertThrows(ResponseStatusException.class, () -> likeService.like(1L, "../../hack"));
    }
}
