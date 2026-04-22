package com.selfhealing.node;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ServiceNodeApplication {
    public static void main(String[] args) {
        SpringApplication.run(ServiceNodeApplication.class, args);
    }
}
