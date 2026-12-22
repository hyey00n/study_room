package com.syntaxerror.api.chat;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ChatService chatService;

    @Test
    void 질문을_보내면_답과_추천_노트를_돌려준다() throws Exception {
        // MockMvc 로 보낸 요청의 접속 주소는 항상 127.0.0.1 이다.
        when(chatService.reply("jwt", "127.0.0.1"))
                .thenReturn(new ChatResponse(
                        "1개 찾았어요.", List.of(new ChatResult(3L, "JWT 구조", "인증", "JWT는 토큰이에요."))));

        mockMvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"jwt\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("1개 찾았어요."))
                .andExpect(jsonPath("$.results[0].id").value(3))
                .andExpect(jsonPath("$.results[0].title").value("JWT 구조"));
    }

    @Test
    void 빈_질문은_400을_돌려준다() throws Exception {
        mockMvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"  \"}"))
                .andExpect(status().isBadRequest());
    }
}
