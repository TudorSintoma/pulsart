package com.pulsart;

import org.springframework.boot.SpringApplication;

/** Runs the app with a temporary database: ./mvnw spring-boot:test-run */
public class TestPulsartApplication {

    public static void main(String[] args) {
        SpringApplication.from(PulsartApplication::main).with(EmbeddedPostgresConfig.class).run(args);
    }
}
