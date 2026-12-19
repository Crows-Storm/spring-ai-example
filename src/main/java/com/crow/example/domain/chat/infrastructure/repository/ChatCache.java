package com.crow.example.domain.chat.infrastructure.repository;

import com.crow.example.domain.chat.infrastructure.ChatInstance;
import org.jetbrains.annotations.NotNull;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatCache extends JpaRepository<@NotNull ChatInstance, @NotNull Long> {

    @Cacheable(value = "chatInstance", key = "#id")
    @NotNull
    Optional<ChatInstance> findById(Long id);

    @Cacheable(value = "chatInstanceList")
    @NotNull
    List<ChatInstance> findAll();

    @CacheEvict(value = {"chatInstance", "chatInstanceList"}, allEntries = true)
    <S extends ChatInstance> S save(S entity);
}
