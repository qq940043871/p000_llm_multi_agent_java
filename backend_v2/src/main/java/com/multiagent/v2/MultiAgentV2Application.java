package com.multiagent.v2;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class MultiAgentV2Application {

    public static void main(String[] args) {
        SpringApplication.run(MultiAgentV2Application.class, args);
    }
}
