package com.crow.example.domain.profile;

import ch.qos.logback.core.util.SystemInfo;
import lombok.Getter;

/**
 * The UserProfile is a
 */

@Getter
public class UserProfile {
    private String prompt;      // a system prompt
    private Workspace workspace;


    private SystemInfo systemInfo;
    private Skills skills;
}

