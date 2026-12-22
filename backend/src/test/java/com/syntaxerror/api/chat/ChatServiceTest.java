package com.syntaxerror.api.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.syntaxerror.api.post.Category;
import com.syntaxerror.api.post.CategoryRepository;
import com.syntaxerror.api.post.Post;
import com.syntaxerror.api.post.PostRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChatServiceTest {

    private final PostRepository postRepository = mock(PostRepository.class);
    private final CategoryRepository categoryRepository = mock(CategoryRepository.class);
    private final ChatService chatService = new ChatService(postRepository, categoryRepository);

    private static final Category AUTH = new Category("인증", 1);

    @Test
    void 인사에는_사용법을_알려준다() {
        ChatResponse response = chatService.reply("안녕");

        assertTrue(response.reply().contains("도우미"));
        assertTrue(response.results().isEmpty());
    }

    @Test
    void 고맙다고_하면_인사로_답한다() {
        assertTrue(chatService.reply("고마워요").reply().contains("다행"));
    }

    @Test
    void 도움말을_물으면_있는_주제를_알려준다() {
        when(categoryRepository.findAllByOrderBySortOrderAscNameAsc())
                .thenReturn(List.of(AUTH, new Category("파이썬", 2)));

        String reply = chatService.reply("도움말").reply();

        assertTrue(reply.contains("인증"));
        assertTrue(reply.contains("파이썬"));
    }

    @Test
    void 질문과_관련된_노트를_찾아서_추천한다() {
        Post jwt = new Post(AUTH, "JWT 구조", "auth/03.md", "JWT는 토큰이에요.", LocalDate.of(2026, 12, 1));
        Post session = new Post(AUTH, "세션 로그인", "auth/05.md", "쿠키에 담아요.", LocalDate.of(2026, 12, 2));
        when(postRepository.findAllWithCategoryAndTags()).thenReturn(List.of(session, jwt));

        ChatResponse response = chatService.reply("JWT가 뭐야?");

        assertEquals(1, response.results().size());
        assertEquals("JWT 구조", response.results().get(0).title());
        assertEquals("인증", response.results().get(0).category());
    }

    @Test
    void 관련_노트가_없으면_없다고_말하고_주제를_안내한다() {
        when(postRepository.findAllWithCategoryAndTags()).thenReturn(List.of());
        when(categoryRepository.findAllByOrderBySortOrderAscNameAsc()).thenReturn(List.of(AUTH));

        ChatResponse response = chatService.reply("소켓");

        assertTrue(response.results().isEmpty());
        assertTrue(response.reply().contains("찾지 못했어요"));
        assertTrue(response.reply().contains("인증"));
    }

    @Test
    void 검색할_단어가_없으면_다시_입력하라고_안내한다() {
        assertTrue(chatService.reply("뭐야?").reply().contains("검색할 단어"));
    }
}
