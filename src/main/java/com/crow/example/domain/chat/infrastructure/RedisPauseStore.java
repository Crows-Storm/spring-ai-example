package com.crow.example.domain.chat.infrastructure;

//import com.crow.example.domain.chat.PausedState;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
//import org.springframework.data.redis.core.StringRedisTemplate;
//import org.springframework.stereotype.Component;
//
//import java.time.Duration;
//import java.util.Optional;
//
//@Component
//@ConditionalOnProperty(name = "agent.pause.store", havingValue = "redis")
//public class RedisPauseStore implements PauseStore {
//
//    private static final Duration TTL = Duration.ofHours(1);
//    private static final String KEY_PREFIX = "agent:pause:";
//
//    private final StringRedisTemplate redis;
//    private final ObjectMapper objectMapper;
//
//    public RedisPauseStore(StringRedisTemplate redis, ObjectMapper objectMapper) {
//        this.redis = redis;
//        this.objectMapper = objectMapper;
//    }
//
//    @Override
//    public void save(PausedState state) {
//        try {
//            String json = objectMapper.writeValueAsString(state);
//            redis.opsForValue().set(KEY_PREFIX + state.pauseId(), json, TTL);
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to save pause state", e);
//        }
//    }
//
//    @Override
//    public Optional<PausedState> load(String pauseId, String sessionId) {
//        String json = redis.opsForValue().get(KEY_PREFIX + pauseId);
//        if (json == null) return Optional.empty();
//        try {
//            PausedState state = objectMapper.readValue(json, PausedState.class);
//            if (!state.sessionId().equals(sessionId)) {
//                return Optional.empty();
//            }
//            return Optional.of(state);
//        } catch (Exception e) {
//            throw new RuntimeException("Failed to load pause state", e);
//        }
//    }
//
//    @Override
//    public boolean remove(String pauseId) {
//        return Boolean.TRUE.equals(redis.delete(KEY_PREFIX + pauseId));
//    }
//
//    @Override
//    public boolean exists(String pauseId) {
//        return Boolean.TRUE.equals(redis.hasKey(KEY_PREFIX + pauseId));
//    }
//}
