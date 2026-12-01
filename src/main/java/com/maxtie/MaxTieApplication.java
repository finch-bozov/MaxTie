package com.maxtie;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MaxTieApplication {
    public static void main(String[] args) {
        SpringApplication.run(MaxTieApplication.class, args);
    }
}
