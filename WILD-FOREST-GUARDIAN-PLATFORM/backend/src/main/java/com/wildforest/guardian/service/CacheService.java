package com.wildforest.guardian.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Small resilient wrapper around Redis. Redis is an optimisation/coordination layer:
 * if it is unavailable the application continues to serve requests from PostgreSQL.
 */
@Service
public class CacheService {
    private static final Logger log = LoggerFactory.getLogger(CacheService.class);
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public CacheService(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    public boolean isUp() {
        try {
            String pong = redis.getConnectionFactory().getConnection().ping();
            return "PONG".equalsIgnoreCase(pong);
        } catch (Exception ex) {
            return false;
        }
    }

    public <T> Optional<T> get(String key, Class<T> type) {
        try {
            String value = redis.opsForValue().get(key);
            if (value == null) return Optional.empty();
            return Optional.of(objectMapper.readValue(value, type));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    public <T> Optional<T> getOrCompute(String key, Class<T> type, Duration ttl, Supplier<T> supplier) {
        Optional<T> cached = get(key, type);
        if (cached.isPresent()) return cached;
        T value = supplier.get();
        if (value != null) {
            try {
                redis.opsForValue().set(key, objectMapper.writeValueAsString(value), ttl);
            } catch (Exception ex) {
                log.debug("Redis cache write failed for {}: {}", key, ex.getMessage());
            }
        }
        return Optional.ofNullable(value);
    }

    public void put(String key, Object value, Duration ttl) {
        try {
            redis.opsForValue().set(key, objectMapper.writeValueAsString(value), ttl);
        } catch (Exception ex) {
            log.debug("Redis cache write failed for {}: {}", key, ex.getMessage());
        }
    }

    public void evictPrefix(String prefix) {
        try {
            var keys = redis.keys(prefix + "*");
            if (keys != null && !keys.isEmpty()) {
                redis.delete(keys);
            }
        } catch (Exception ex) {
            log.debug("Redis eviction failed for {}: {}", prefix, ex.getMessage());
        }
    }

    public long increment(String key, Duration ttl) {
        try {
            Long value = redis.opsForValue().increment(key);
            if (value != null && value == 1L) {
                redis.expire(key, ttl);
            }
            return value == null ? 0 : value;
        } catch (Exception ex) {
            return 0;
        }
    }

    public void delete(String key) {
        try {
            redis.delete(key);
        } catch (Exception ignored) {
        }
    }
}
