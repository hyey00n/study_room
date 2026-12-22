package com.syntaxerror.api.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** 관리자 아이디·비밀번호를 확인하고, 맞으면 로그인 토큰을 내준다. */
@Service
public class AdminAuthService {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String username;
    private final String passwordHash;
    private final JwtService jwtService;

    public AdminAuthService(AdminProperties properties, JwtService jwtService) {
        this.username = properties.username() == null ? "" : properties.username();
        String password = properties.password() == null ? "" : properties.password();
        // 평문 비밀번호는 메모리에 오래 두지 않고, 시작할 때 bcrypt 해시로만 바꿔 보관한다.
        this.passwordHash = password.isBlank() ? null : encoder.encode(password);
        this.jwtService = jwtService;
    }

    public boolean isConfigured() {
        return !username.isBlank() && passwordHash != null && jwtService.isConfigured();
    }

    public TokenResponse login(LoginRequest request) {
        if (!isConfigured()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "관리자 설정(ADMIN_USERNAME, ADMIN_PASSWORD, JWT_SECRET)이 없어요.");
        }
        // 아이디가 틀려도 비밀번호 검사를 똑같이 실행해서 걸리는 시간 차이로 아이디를 알아내지 못하게 한다.
        boolean usernameOk = MessageDigest.isEqual(
                username.getBytes(StandardCharsets.UTF_8), request.username().getBytes(StandardCharsets.UTF_8));
        boolean passwordOk = encoder.matches(request.password(), passwordHash);
        if (!usernameOk || !passwordOk) {
            throw new UnauthorizedException("아이디 또는 비밀번호가 올바르지 않아요.");
        }
        return new TokenResponse(jwtService.issue(username));
    }
}
