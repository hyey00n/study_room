package com.syntaxerror.api.chat.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class AiUsageLimiterTest {

    /** 테스트에서 날짜를 마음대로 바꾸려고 만든 가짜 시계 */
    private static class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-22T01:00:00Z");

        void nextDay() {
            now = now.plusSeconds(24 * 60 * 60);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void 방문자_한도를_넘으면_막고_다른_방문자는_쓸_수_있다() {
        AiUsageLimiter limiter = new AiUsageLimiter(2, 100, new MutableClock());

        assertTrue(limiter.tryUse("a"));
        assertTrue(limiter.tryUse("a"));
        assertFalse(limiter.tryUse("a"));
        assertTrue(limiter.tryUse("b"));
    }

    @Test
    void 전체_한도를_넘으면_누구든_막는다() {
        AiUsageLimiter limiter = new AiUsageLimiter(10, 2, new MutableClock());

        assertTrue(limiter.tryUse("a"));
        assertTrue(limiter.tryUse("b"));
        assertFalse(limiter.tryUse("c"));
    }

    @Test
    void 날짜가_바뀌면_다시_센다() {
        MutableClock clock = new MutableClock();
        AiUsageLimiter limiter = new AiUsageLimiter(1, 1, clock);

        assertTrue(limiter.tryUse("a"));
        assertFalse(limiter.tryUse("a"));

        clock.nextDay();

        assertTrue(limiter.tryUse("a"));
    }
}
