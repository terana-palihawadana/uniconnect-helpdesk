package com.uniconnect.helpdesk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling   // his enables Spring’s scheduler for background jobs
public class UniconnectHelpdeskApplication {

    public static void main(String[] args) {
        SpringApplication.run(UniconnectHelpdeskApplication.class, args);
    }
}
