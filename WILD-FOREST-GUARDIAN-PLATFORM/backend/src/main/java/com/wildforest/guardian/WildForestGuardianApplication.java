package com.wildforest.guardian;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class WildForestGuardianApplication {
    public static void main(String[] args) {
        SpringApplication.run(WildForestGuardianApplication.class, args);
    }
}
