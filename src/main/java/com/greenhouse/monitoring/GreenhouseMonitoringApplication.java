package com.greenhouse.monitoring;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GreenhouseMonitoringApplication {

    public static void main(String[] args) {
        SpringApplication.run(GreenhouseMonitoringApplication.class, args);
    }
}
