package com.gemstock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Gemstock API: type a stone code, get every detail and the price in a second.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class GemstockApplication {

    public static void main(String[] args) {
        SpringApplication.run(GemstockApplication.class, args);
    }
}
