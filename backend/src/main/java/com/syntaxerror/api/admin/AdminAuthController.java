package com.syntaxerror.api.admin;

import com.syntaxerror.api.common.AttemptCounter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * 관리자 로그인 API (POST /api/admin/login).
 * 비밀번호 무작위 대입을 막으려고, 한 IP 에서 10분 안에 5번 틀리면 잠깐 막는다. (429)
 */
@RestController
@RequestMapping("/api/admin")
public class AdminAuthController {

    private static final int MAX_FAILURES = 5;
    private static final Duration BLOCK_TIME = Duration.ofMinutes(10);

    private final AdminAuthService authService;
    private final AttemptCounter failures = new AttemptCounter(MAX_FAILURES, BLOCK_TIME);

    public AdminAuthController(AdminAuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        String ip = http.getRemoteAddr();
        if (failures.isLimited(ip)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "로그인 시도가 너무 많아요.");
        }
        try {
            TokenResponse token = authService.login(request);
            failures.reset(ip); // 성공하면 실패 기록을 지운다.
            return token;
        } catch (UnauthorizedException e) {
            failures.add(ip); // 아이디나 비밀번호가 틀렸을 때만 센다.
            throw e;
        }
    }
}
