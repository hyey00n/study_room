package com.syntaxerror.api.like;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(LikeController.class)
class LikeControllerTest {

    private static final String VISITOR = "3f2b8c1e-aaaa-4bbb-8ccc-123456789abc";

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    LikeService likeService;

    @Test
    void 하트_상태를_조회한다() throws Exception {
        when(likeService.status(1L, VISITOR)).thenReturn(new LikeResponse(4, false));

        mockMvc.perform(get("/api/posts/1/likes").param("visitorId", VISITOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(4))
                .andExpect(jsonPath("$.liked").value(false));
    }

    @Test
    void 하트를_누르면_늘어난_개수를_돌려준다() throws Exception {
        when(likeService.like(1L, VISITOR)).thenReturn(new LikeResponse(5, true));

        mockMvc.perform(put("/api/posts/1/like").param("visitorId", VISITOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(5))
                .andExpect(jsonPath("$.liked").value(true));
    }

    @Test
    void 하트를_취소한다() throws Exception {
        when(likeService.unlike(1L, VISITOR)).thenReturn(new LikeResponse(4, false));

        mockMvc.perform(delete("/api/posts/1/like").param("visitorId", VISITOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liked").value(false));
    }
}
