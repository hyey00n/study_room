package com.syntaxerror.api.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "a".repeat(40);

    private JwtService service(String secret) {
        return new JwtService(new AdminProperties("admin", "pw", secret, 120));
    }

    @Test
    void 발급한_토큰은_검증을_통과하고_아이디를_돌려준다() {
        JwtService jwt = service(SECRET);

        assertEquals("admin", jwt.verify(jwt.issue("admin")));
    }

    @Test
    void 다른_비밀키로_서명한_토큰은_거부한다() {
        String token = service(SECRET).issue("admin");

        assertThrows(RuntimeException.class, () -> service("b".repeat(40)).verify(token));
    }

    @Test
    void 변조된_토큰은_거부한다() {
        JwtService jwt = service(SECRET);
        String token = jwt.issue("admin");

        assertThrows(RuntimeException.class, () -> jwt.verify(token + "x"));
    }

    @Test
    void 비밀키가_짧으면_설정되지_않은_것으로_본다() {
        assertFalse(service("short").isConfigured());
        assertTrue(service(SECRET).isConfigured());
    }
}
