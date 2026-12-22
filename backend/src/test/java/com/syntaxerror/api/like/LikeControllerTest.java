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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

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

    @Test
    void 한_IP가_너무_자주_누르면_429를_돌려준다() throws Exception {
        when(likeService.like(1L, VISITOR)).thenReturn(new LikeResponse(5, true));
        // 다른 테스트의 횟수와 섞이지 않도록 이 테스트만 다른 IP 로 요청한다.
        RequestPostProcessor fromOtherIp = request -> {
            request.setRemoteAddr("10.0.0.99");
            return request;
        };

        for (int i = 0; i < 30; i++) {
            mockMvc.perform(put("/api/posts/1/like").param("visitorId", VISITOR).with(fromOtherIp))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(put("/api/posts/1/like").param("visitorId", VISITOR).with(fromOtherIp))
                .andExpect(status().isTooManyRequests());
    }
}
