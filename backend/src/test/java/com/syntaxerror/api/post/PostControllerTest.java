package com.syntaxerror.api.post;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PostController.class)
class PostControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    PostService postService;

    @Test
    void 글_상세를_조회하면_200과_본문을_돌려준다() throws Exception {
        when(postService.get(1L))
                .thenReturn(new PostDetailResponse(
                        1L, "인코딩 · 해시 · bcrypt", "인증", List.of("인증"), "## 개념", LocalDate.of(2026, 12, 17), true));

        mockMvc.perform(get("/api/posts/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("인코딩 · 해시 · bcrypt"))
                .andExpect(jsonPath("$.category").value("인증"))
                .andExpect(jsonPath("$.tags[0]").value("인증"));
    }

    @Test
    void 없는_글을_조회하면_404를_돌려준다() throws Exception {
        when(postService.get(999L)).thenThrow(new PostNotFoundException(999L));

        mockMvc.perform(get("/api/posts/999")).andExpect(status().isNotFound());
    }

    @Test
    void 카테고리_목록을_조회하면_200을_돌려준다() throws Exception {
        when(postService.categories()).thenReturn(List.of(new CategoryResponse(1L, "인증")));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("인증"));
    }
}
