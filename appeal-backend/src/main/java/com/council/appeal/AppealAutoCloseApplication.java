package com.council.appeal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AppealAutoCloseApplication {

    public static void main(String[] args) {
        SpringApplication.run(AppealAutoCloseApplication.class, args);
    }
}
