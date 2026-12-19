package com.crow.example.domain.chat.infrastructure.repository;

import com.crow.example.domain.chat.infrastructure.AgentRole;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

// Max data number maybe has 10 ~ 20?
@Repository
public interface AgentRoleRepository extends JpaRepository<@NotNull AgentRole, @NotNull Long> {
}
