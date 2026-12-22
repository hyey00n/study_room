package com.syntaxerror.api.health;

import java.util.Map;
import javax.sql.DataSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 서버와 DB 연결 상태를 확인하는 API.
 * 배포 후 서버가 살아 있는지 확인하는 용도로도 사용한다.
 */
@RestController
public class HealthController {

    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        try (var connection = dataSource.getConnection()) {
            boolean valid = connection.isValid(2);
            if (valid) {
                return ResponseEntity.ok(Map.of("status", "UP", "db", "UP"));
            }
        } catch (Exception e) {
            // DB에 연결하지 못한 경우 아래에서 503으로 응답한다.
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("status", "DOWN", "db", "DOWN"));
    }
}
