package com.example.aiproject.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateIntervalUnit;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Aspect
@Component
@ConditionalOnBean(RedissonClient.class)
public class RateLimitAspect {

    @FunctionalInterface
    public interface PermitChecker {
        boolean allow(String key, long permits, long intervalSeconds);
    }

    private final PermitChecker permitChecker;
    private final Supplier<String> requestIdentity;

    @Autowired
    public RateLimitAspect(RedissonClient redissonClient, HttpServletRequest request) {
        this((key, permits, intervalSeconds) -> {
            RRateLimiter limiter = redissonClient.getRateLimiter(key);
            limiter.trySetRate(RateType.OVERALL, permits, intervalSeconds, RateIntervalUnit.SECONDS);
            return limiter.tryAcquire();
        }, () -> request.getRemoteAddr() + ":" + request.getRequestURI());
    }

    public RateLimitAspect(PermitChecker permitChecker, Supplier<String> requestIdentity) {
        this.permitChecker = permitChecker;
        this.requestIdentity = requestIdentity;
    }

    @Around("@annotation(rateLimit)")
    public Object around(ProceedingJoinPoint joinPoint, RateLimit rateLimit) throws Throwable {
        var key = key(rateLimit);
        if (!permitChecker.allow(key, rateLimit.permits(), rateLimit.intervalSeconds())) {
            throw new RateLimitExceededException(key);
        }
        return joinPoint.proceed();
    }

    public Object around(Object target, Supplier<?> invocation) {
        var rateLimit = target.getClass().getAnnotation(RateLimit.class);
        if (rateLimit == null) {
            return invocation.get();
        }
        var key = key(rateLimit);
        if (!permitChecker.allow(key, rateLimit.permits(), rateLimit.intervalSeconds())) {
            throw new RateLimitExceededException(key);
        }
        return invocation.get();
    }

    private String key(RateLimit rateLimit) {
        return "ai-project-generator:rate:" + rateLimit.name() + ":" + requestIdentity.get();
    }
}
