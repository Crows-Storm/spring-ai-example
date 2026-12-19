package com.crow.example.domain.chat.service;

import com.crow.example.domain.chat.infrastructure.AgentRole;
import com.crow.example.domain.chat.infrastructure.repository.AgentRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AgentRoleService {

    private final AgentRoleRepository repository;

    private static final String AGENT_ROLE_KEY  = "agent:role";
    private static final String AGENT_ROLE_LIST = "agent:role:list";

    @Cacheable(value = AGENT_ROLE_KEY,
            key = "#id",
            unless = "#result == null")
    public Optional<AgentRole> findById(Long id) {
        return repository.findById(id);
    }

    @Cacheable(value = AGENT_ROLE_LIST, key = "'all'")
    public List<AgentRole> findAll() {
        return repository.findAll();
    }

    @Caching(
            put   = @CachePut(value = AGENT_ROLE_KEY, key = "#result.id"),
            evict = @CacheEvict(value = AGENT_ROLE_LIST, allEntries = true)
    )
    public AgentRole save(AgentRole entity) {
        return repository.save(entity);
    }

    @Caching(evict = {
            @CacheEvict(value = AGENT_ROLE_KEY,  key = "#id"),
            @CacheEvict(value = AGENT_ROLE_LIST, allEntries = true)
    })
    public void deleteById(Long id) {
        repository.deleteById(id);
    }
}
