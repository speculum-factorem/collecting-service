package com.greenhouse.mock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties
public class MockEsp32Application {
    public static void main(String[] args) {
        SpringApplication.run(MockEsp32Application.class, args);
    }
}
