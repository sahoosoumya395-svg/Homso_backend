package com.homso;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class HomsoApplication {

    public static void main(String[] args) {

        SpringApplication.run(
                HomsoApplication.class, args);
    }
}