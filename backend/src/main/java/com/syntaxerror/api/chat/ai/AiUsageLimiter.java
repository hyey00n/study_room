package com.syntaxerror.api.chat.ai;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * AI 답변을 하루에 몇 번까지 쓸 수 있는지 세는 장치예요. (AI 호출은 돈이 들어서 꼭 필요해요)
 *
 *  - 방문자 한 명(IP)당 하루 N번
 *  - 전체 합쳐서 하루 M번
 * 날짜가 바뀌면 0부터 다시 세요. 서버를 껐다 켜도 0부터 다시 세요(메모리에만 저장).
 */
@Component
public class AiUsageLimiter {

    private final int perClientLimit;
    private final int totalLimit;
    private final Clock clock;

    private LocalDate today;
    private int totalCount;
    private final Map<String, Integer> clientCounts = new HashMap<>();

    @Autowired
    public AiUsageLimiter(
            @Value("${ai.daily-limit-per-client:20}") int perClientLimit,
            @Value("${ai.daily-limit-total:200}") int totalLimit) {
        this(perClientLimit, totalLimit, Clock.system(ZoneId.of("Asia/Seoul")));
    }

    AiUsageLimiter(int perClientLimit, int totalLimit, Clock clock) {
        this.perClientLimit = perClientLimit;
        this.totalLimit = totalLimit;
        this.clock = clock;
    }

    /** 오늘 더 쓸 수 있으면 한 번 쓴 것으로 세고 true, 한도를 넘었으면 false. */
    public synchronized boolean tryUse(String clientId) {
        resetIfNewDay();
        int used = clientCounts.getOrDefault(clientId, 0);
        if (used >= perClientLimit || totalCount >= totalLimit) {
            return false;
        }
        clientCounts.put(clientId, used + 1);
        totalCount++;
        return true;
    }

    private void resetIfNewDay() {
        LocalDate now = LocalDate.now(clock);
        if (!now.equals(today)) {
            today = now;
            totalCount = 0;
            clientCounts.clear();
        }
    }
}
