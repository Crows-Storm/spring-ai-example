package com.crow.example.common.decorator;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@AllArgsConstructor
@NoArgsConstructor
public class Workspace {

    // workspace name, can custom
    private String name;

    // workspace root path, e.g.: /Users/username/project/spring-ai-example
    private String root;
}
