package com.example.aiproject.ratelimit;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateLimitAspectTest {

    @Test
    void allowsRequestWhenLimiterHasPermit() throws Throwable {
        var aspect = new RateLimitAspect((key, permits, interval) -> true, () -> "127.0.0.1");
        var invocation = new Invocation();

        var result = aspect.around(invocation, invocation::call);

        assertThat(result).isEqualTo("ok");
        assertThat(invocation.calls).isEqualTo(1);
    }

    @Test
    void rejectsRequestWhenLimiterIsExhausted() {
        var aspect = new RateLimitAspect((key, permits, interval) -> false, () -> "127.0.0.1");
        var invocation = new Invocation();

        assertThatThrownBy(() -> aspect.around(invocation, invocation::call))
                .isInstanceOf(RateLimitExceededException.class);
        assertThat(invocation.calls).isZero();
    }

    @RateLimit(name = "generation", permits = 2, intervalSeconds = 60)
    private static final class Invocation {
        private int calls;
        private String call() { calls++; return "ok"; }
    }
}
