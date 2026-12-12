package com.crow.example.domain.chat.infrastructure;

import com.crow.example.domain.chat.PausedState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Repository
@RequiredArgsConstructor
//@ConditionalOnMissingBean(PauseStore.class)
public class InMemoryPauseStore implements PauseStore {

    private record Entry(PausedState state, Instant createdAt) {}

    private final Map<String, Entry> store = new ConcurrentHashMap<>();

    private static final long TTL_SECONDS = 3600; // 1 hour

    @Override
    public void save(PausedState state) {
        store.put(state.pauseId(), new Entry(state, Instant.now()));
    }

    @Override
    public Optional<PausedState> load(String pauseId, String sessionId) {
        Entry entry = store.get(pauseId);
        if (entry == null) return Optional.empty();
        if (entry.createdAt().plusSeconds(TTL_SECONDS).isBefore(Instant.now())) {
            store.remove(pauseId);
            return Optional.empty();
        }
        // Verify session ownership to prevent cross-session data access.
        if (!entry.state().sessionId().equals(sessionId)) {
            return Optional.empty();
        }
        return Optional.of(entry.state());
    }

    @Override
    public boolean remove(String pauseId) {
        return store.remove(pauseId) != null;
    }

    @Override
    public boolean exists(String pauseId) {
        Entry entry = store.get(pauseId);
        if (entry == null) return false;
        if (entry.createdAt().plusSeconds(TTL_SECONDS).isBefore(Instant.now())) {
            store.remove(pauseId);
            return false;
        }
        return true;
    }
}