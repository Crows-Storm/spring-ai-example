package com.crow.example.domain.chat.infrastructure;

import com.crow.example.domain.chat.PausedState;

import java.util.Optional;

public interface PauseStore {

    void save(PausedState state);

    Optional<PausedState> load(String pauseId, String sessionId);

    boolean remove(String pauseId);

    boolean exists(String pauseId);
}
