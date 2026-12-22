package com.syntaxerror.api.admin;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AdminAuthInterceptorTest {

    private final JwtService jwt = new JwtService(new AdminProperties("admin", "pw", "a".repeat(40), 120));
    private final AdminAuthInterceptor interceptor = new AdminAuthInterceptor(jwt);

    private boolean call(String authorization) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/admin/posts");
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }
        return interceptor.preHandle(request, new MockHttpServletResponse(), new Object());
    }

    @Test
    void 올바른_토큰이면_통과한다() {
        assertTrue(call("Bearer " + jwt.issue("admin")));
    }

    @Test
    void 토큰이_없으면_401() {
        assertThrows(UnauthorizedException.class, () -> call(null));
    }

    @Test
    void 엉뚱한_토큰이면_401() {
        assertThrows(UnauthorizedException.class, () -> call("Bearer abc.def.ghi"));
    }
}
