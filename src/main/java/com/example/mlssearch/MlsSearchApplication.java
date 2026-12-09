package com.example.mlssearch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Spring Boot entry point for the MLS listing search application. */
@SpringBootApplication
public class MlsSearchApplication {
    /** Starts the embedded web application. */
    public static void main(String[] args) {
        SpringApplication.run(MlsSearchApplication.class, args);
    }
}
