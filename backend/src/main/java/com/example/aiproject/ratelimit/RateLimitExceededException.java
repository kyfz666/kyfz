package com.example.aiproject.ratelimit;

public class RateLimitExceededException extends RuntimeException {

    public RateLimitExceededException(String key) {
        super("请求频率超过限制: " + key);
    }
}
