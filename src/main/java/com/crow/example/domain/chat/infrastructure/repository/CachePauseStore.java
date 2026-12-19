package com.crow.example.domain.chat.infrastructure.repository;

import com.crow.example.domain.chat.PendingTurn;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class CachePauseStore implements PauseStore {

    @Override
    @CachePut(value = CACHE_PAUSE_KEY, key = "#state.pauseId")
    public PendingTurn save(PendingTurn state) {
        return state;
    }

    @Override
    @Cacheable(value = CACHE_PAUSE_KEY, key = "#pauseId", unless = "#result == null")
    public Optional<PendingTurn> load(String pauseId) {
        return Optional.empty();
    }

    @Override
    @CacheEvict(value = CACHE_PAUSE_KEY, key = "#pauseId")
    public boolean remove(String pauseId) {
        return true;
    }
}