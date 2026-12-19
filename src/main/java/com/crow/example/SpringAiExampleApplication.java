package com.crow.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class SpringAiExampleApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpringAiExampleApplication.class, args);
    }

}
