package com.syntaxerror.api.health;

import java.util.Map;
import javax.sql.DataSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 서버와 DB 연결 상태를 확인하는 API (GET /health).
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
        if (isDatabaseUp()) {
            return ResponseEntity.ok(Map.of("status", "UP", "db", "UP"));
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("status", "DOWN", "db", "DOWN"));
    }

    /** DB에 연결해서 2초 안에 응답이 오는지 확인한다. 연결에 실패하면 false. */
    private boolean isDatabaseUp() {
        try (var connection = dataSource.getConnection()) {
            return connection.isValid(2);
        } catch (Exception e) {
            return false;
        }
    }
}
