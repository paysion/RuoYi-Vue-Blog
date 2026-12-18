package com.ruoyi.blog.common;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;

@Component
public class SnowflakeIdGenerator {
    private static final long START_TIMESTAMP = 1700000000000L;
    private static final AtomicInteger sequence = new AtomicInteger(0);

    public String nextId() {
        long timestamp = System.currentTimeMillis() - START_TIMESTAMP;
        int seq = sequence.incrementAndGet() & 0xFFF;
        return String.valueOf((timestamp << 12) | seq);
    }
}
