package com.syntaxerror.api.common;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * "한 사람(IP)이 정해진 시간 안에 몇 번 했는지" 세는 작은 도구예요.
 * 비밀번호 무작위 대입이나 하트 도배 같은 남용을 막는 데 써요.
 *
 * 사용 순서
 *  1. isLimited(key) 로 이미 한도에 닿았는지 확인한다.   (닿았으면 요청을 거절한다)
 *  2. 막고 싶은 행동이 일어나면 add(key) 로 한 번 센다.
 *  3. 필요하면 reset(key) 로 0부터 다시 센다.            (예: 로그인에 성공했을 때)
 *
 * 처음 센 순간부터 window 시간이 지나면 자동으로 0부터 다시 세요.
 * 서버를 껐다 켜면 기록이 사라져요. (메모리에만 저장해요)
 */
public class AttemptCounter {

    /** 기록이 이만큼 쌓이면 시간이 지난 기록을 청소한다. (메모리가 계속 늘지 않게) */
    private static final int CLEANUP_SIZE = 1000;

    /** 한 사람의 기록: 세기 시작한 시각 + 센 횟수 */
    private record Record(Instant start, int count) {
    }

    private final int maxAttempts;
    private final Duration window;
    private final Clock clock;
    private final Map<String, Record> records = new HashMap<>();

    public AttemptCounter(int maxAttempts, Duration window) {
        this(maxAttempts, window, Clock.systemUTC());
    }

    AttemptCounter(int maxAttempts, Duration window, Clock clock) {
        this.maxAttempts = maxAttempts;
        this.window = window;
        this.clock = clock;
    }

    /** 이미 한도에 닿았으면 true */
    public synchronized boolean isLimited(String key) {
        Record record = currentRecord(key);
        return record != null && record.count() >= maxAttempts;
    }

    /** 한 번 센다. */
    public synchronized void add(String key) {
        if (records.size() > CLEANUP_SIZE) {
            records.values().removeIf(this::isExpired);
        }
        Record record = currentRecord(key);
        if (record == null) {
            records.put(key, new Record(Instant.now(clock), 1));
        } else {
            records.put(key, new Record(record.start(), record.count() + 1));
        }
    }

    /** 이 사람의 기록을 지운다. */
    public synchronized void reset(String key) {
        records.remove(key);
    }

    /** 시간이 지나지 않은 기록만 돌려준다. 지난 기록은 지우고 null 을 돌려준다. */
    private Record currentRecord(String key) {
        Record record = records.get(key);
        if (record != null && isExpired(record)) {
            records.remove(key);
            return null;
        }
        return record;
    }

    private boolean isExpired(Record record) {
        return !Instant.now(clock).isBefore(record.start().plus(window));
    }
}
