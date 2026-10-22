package com.trustmesh.client;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import com.trustmesh.common.exception.TooManyRequestsException;

@Component
public class LookupRateLimiter {

    private static final int MAX_REQUESTS = 30;
    private static final long WINDOW_SECONDS = 60;

    private final Map<String, Deque<Instant>> requestBuckets = new ConcurrentHashMap<>();

    public void check(String clientIp) {
        Instant now = Instant.now();
        Instant windowStart = now.minusSeconds(WINDOW_SECONDS);

        requestBuckets.compute(clientIp, (key, queue) -> {
            if (queue == null) {
                queue = new ArrayDeque<>();
            }
            while (!queue.isEmpty() && queue.peekFirst().isBefore(windowStart)) {
                queue.pollFirst();
            }
            if (queue.size() >= MAX_REQUESTS) {
                throw new TooManyRequestsException("Rate limit exceeded for client lookup. Please try again later.");
            }
            queue.addLast(now);
            return queue;
        });
    }
}