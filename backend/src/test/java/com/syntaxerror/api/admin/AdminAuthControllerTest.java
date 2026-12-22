package com.syntaxerror.api.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(AdminAuthController.class)
class AdminAuthControllerTest {

    private static final String BODY = "{\"username\":\"admin\",\"password\":\"틀린값\"}";

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    AdminAuthService authService;

    @Test
    void 로그인에_성공하면_토큰을_돌려준다() throws Exception {
        when(authService.login(any())).thenReturn(new TokenResponse("토큰"));

        mockMvc.perform(post("/api/admin/login").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("토큰"));
    }

    @Test
    void 다섯_번_틀리면_그_IP는_잠시_막힌다() throws Exception {
        when(authService.login(any())).thenThrow(new UnauthorizedException("틀렸어요"));
        // 다른 테스트의 횟수와 섞이지 않도록 이 테스트만 다른 IP 로 요청한다.
        RequestPostProcessor fromOtherIp = request -> {
            request.setRemoteAddr("10.0.0.50");
            return request;
        };

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/admin/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(BODY)
                            .with(fromOtherIp))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY)
                        .with(fromOtherIp))
                .andExpect(status().isTooManyRequests());
    }
}
