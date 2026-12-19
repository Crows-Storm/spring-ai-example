package com.crow.example.domain.chat.infrastructure;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.util.List;
import java.util.Set;


@Getter
@AllArgsConstructor(staticName = "of")
@NoArgsConstructor
@Entity
@Table
public class AgentRole implements Serializable {

    @Id
    @Setter
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String description;
    private String identity;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "agent_role_responsibilities", joinColumns = @JoinColumn(name = "role_id"))
    @Column(name = "responsibility")
    private List<String> responsibilities;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "agent_role_rules", joinColumns = @JoinColumn(name = "role_id"))
    @Column(name = "rule")
    private List<String> rules;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "agent_role_tool_guidance", joinColumns = @JoinColumn(name = "role_id"))
    @Column(name = "guidance")
    private Set<String> toolGuidance;

    private String outputStyle;
    private String fallback;
}
