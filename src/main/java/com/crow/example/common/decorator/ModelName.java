package com.crow.example.common.decorator;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum ModelName {

    // deepseek
    DEEP_SEEK_FLASH("deepseek", "deepseek-v4-flash"),
    DEEP_SEEK_PRO("deepseek", "deepseek-v4-pro");

    // other provider claude/openAI/grok...

    private String provider;
    private String name;
}
