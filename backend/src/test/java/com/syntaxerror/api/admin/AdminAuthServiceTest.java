package com.syntaxerror.api.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class AdminAuthServiceTest {

    private static final String SECRET = "a".repeat(40);

    private AdminAuthService service(String username, String password, String secret) {
        AdminProperties props = new AdminProperties(username, password, secret, 120);
        return new AdminAuthService(props, new JwtService(props));
    }

    @Test
    void 아이디와_비밀번호가_맞으면_토큰을_돌려준다() {
        AdminAuthService auth = service("admin", "test-pass-1", SECRET);

        assertNotNull(auth.login(new LoginRequest("admin", "test-pass-1")).token());
    }

    @Test
    void 비밀번호가_틀리면_401() {
        AdminAuthService auth = service("admin", "test-pass-1", SECRET);

        assertThrows(UnauthorizedException.class, () -> auth.login(new LoginRequest("admin", "wrong")));
    }

    @Test
    void 아이디가_틀리면_401() {
        AdminAuthService auth = service("admin", "test-pass-1", SECRET);

        assertThrows(UnauthorizedException.class, () -> auth.login(new LoginRequest("other", "test-pass-1")));
    }

    @Test
    void 관리자_설정이_없으면_503() {
        AdminAuthService auth = service("", "", "");

        ResponseStatusException e =
                assertThrows(ResponseStatusException.class, () -> auth.login(new LoginRequest("admin", "x")));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, e.getStatusCode());
    }
}
