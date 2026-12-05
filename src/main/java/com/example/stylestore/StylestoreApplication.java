package com.example.stylestore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class StylestoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(StylestoreApplication.class, args);
    }
}
