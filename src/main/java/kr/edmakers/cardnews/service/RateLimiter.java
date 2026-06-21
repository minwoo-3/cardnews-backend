package kr.edmakers.cardnews.service;

import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 아주 단순한 인메모리 rate limit. key별로 windowMs 동안 max 회까지 허용.
 * (기존 src/lib/rateLimit.js 포팅 — 인스턴스별 동작, 과도한 연타 방어 수준)
 */
@Component
public class RateLimiter {

    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    public record Result(boolean ok, long retryAfterSec) {}

    public Result check(String key, int max, long windowMs) {
        long now = System.currentTimeMillis();
        Deque<Long> arr = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (arr) {
            while (!arr.isEmpty() && now - arr.peekFirst() >= windowMs) arr.pollFirst();
            if (arr.size() >= max) {
                long retryAfter = (long) Math.ceil((windowMs - (now - arr.peekFirst())) / 1000.0);
                return new Result(false, retryAfter);
            }
            arr.addLast(now);
            return new Result(true, 0);
        }
    }

    public Result check(String key) {
        return check(key, 10, 60_000);
    }
}
