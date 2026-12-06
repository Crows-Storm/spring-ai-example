package com.crow.example.common.config.agent;

import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;

@Configuration
public class SessionConfig {

    /**
     * The Session Service bean is a default, can custom Session service Bean by LLM in AgentConfig
     * @return
     */
    @Bean("defaultSessionService")
    public SessionService sessionService() {
        var repository = InMemorySessionRepository.builder().build();

        // An interface can be abstracted out separately, allowing different models to employ different conversation memory strategies
        return DefaultSessionService.builder()
                .sessionRepository(repository)
                .defaultTimeToLive(Duration.ofDays(30)) // 60 day
                .allowSystemMessages(false)             // can store SystemMessage? default false
                .build();
    }

    @Bean("defaultSessionAdvisors")
    public List<Advisor> defaultSessionAdvisors(SessionService defaultSessionService) {
        return SessionAdvisors.builder(defaultSessionService)
                .compaction(
                        new TurnCountTrigger(20),
                        WindowCompactionStrategy.builder().lastTurns(10).build()
                )
                .build();
    }
}
