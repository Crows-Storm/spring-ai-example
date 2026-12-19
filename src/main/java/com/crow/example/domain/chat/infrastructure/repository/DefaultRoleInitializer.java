package com.crow.example.domain.chat.infrastructure.repository;

import com.crow.example.domain.chat.infrastructure.AgentRole;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Agent role initializer application
 * Will Application runed after to run this initializer
 */
@Component
@RequiredArgsConstructor
public class DefaultRoleInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DefaultRoleInitializer.class);

    private final AgentRoleRepository agentRoleCache;
    private final List<AgentRole> defaultAgentRoles;

    @Override
    @Transactional
    @CacheEvict(value = {"agentRole", "agentRoleList"}, allEntries = true)
    public void run(ApplicationArguments args) {
        long existing = agentRoleCache.count();
        if (existing > 0) {
            log.info("AgentRole has {} data，skip role initialization.", existing);
            return;
        }

        log.info("AgentRole is empty，Start wire {} default role", defaultAgentRoles.size());
        agentRoleCache.saveAll(defaultAgentRoles);
        log.info("Default Role initialized.");
    }
}