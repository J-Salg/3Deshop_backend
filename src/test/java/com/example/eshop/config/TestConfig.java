package com.example.eshop.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;

@TestConfiguration
public class TestConfig {

    @Bean
    @Primary
    @Profile("test")
    public CommandLineRunner testDataLoader() {
        return args -> {};
    }
}
