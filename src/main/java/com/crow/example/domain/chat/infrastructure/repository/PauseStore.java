package com.crow.example.domain.chat.infrastructure.repository;

import com.crow.example.domain.chat.PendingTurn;

import java.util.Optional;

public interface PauseStore {

    String CACHE_PAUSE_KEY = "chat:pause";

    PendingTurn save(PendingTurn state);

    Optional<PendingTurn> load(String pauseId);

    boolean remove(String pauseId);
}
