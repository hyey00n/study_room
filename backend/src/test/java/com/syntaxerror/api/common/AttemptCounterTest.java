package com.syntaxerror.api.common;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class AttemptCounterTest {

    /** 테스트에서 시간을 마음대로 흘려보내려고 만든 가짜 시계 */
    private static class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-22T01:00:00Z");

        void passMinutes(long minutes) {
            now = now.plusSeconds(minutes * 60);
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
    void 한도에_닿기_전에는_막지_않는다() {
        AttemptCounter counter = new AttemptCounter(3, Duration.ofMinutes(10), new MutableClock());

        counter.add("a");
        counter.add("a");

        assertFalse(counter.isLimited("a"));
    }

    @Test
    void 한도에_닿으면_그_사람만_막는다() {
        AttemptCounter counter = new AttemptCounter(3, Duration.ofMinutes(10), new MutableClock());

        counter.add("a");
        counter.add("a");
        counter.add("a");

        assertTrue(counter.isLimited("a"));
        assertFalse(counter.isLimited("b"));
    }

    @Test
    void 시간이_지나면_다시_쓸_수_있다() {
        MutableClock clock = new MutableClock();
        AttemptCounter counter = new AttemptCounter(1, Duration.ofMinutes(10), clock);

        counter.add("a");
        assertTrue(counter.isLimited("a"));

        clock.passMinutes(10);

        assertFalse(counter.isLimited("a"));
    }

    @Test
    void reset_하면_0부터_다시_센다() {
        AttemptCounter counter = new AttemptCounter(1, Duration.ofMinutes(10), new MutableClock());

        counter.add("a");
        counter.reset("a");

        assertFalse(counter.isLimited("a"));
    }
}
