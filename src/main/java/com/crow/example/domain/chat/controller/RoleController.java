package com.crow.example.domain.chat.controller;

import com.crow.example.domain.chat.Role;
import com.crow.example.domain.chat.infrastructure.factory.EntityConversion;
import com.crow.example.domain.chat.infrastructure.repository.AgentRoleRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/role")
@RequiredArgsConstructor
@Tag(name = "Role", description = "Agent role for workspace and conversation role APIs")
public class RoleController {

    private final AgentRoleRepository roleCache;

    @GetMapping("/{id}")
    @Operation(summary = "Get agent role by ID")
    public Role findById(@PathVariable Long id) {
        log.info("Finding agent role by id={}", id);
        return roleCache.findById(id).map(EntityConversion::roleToObjectValue).orElse(null);
    }

    @GetMapping
    @Operation(summary = "List all agent roles")
    public List<Role> findAll() {
        log.info("Listing all agent roles");
        return roleCache.findAll().stream().map(EntityConversion::roleToObjectValue).toList();
    }
}
