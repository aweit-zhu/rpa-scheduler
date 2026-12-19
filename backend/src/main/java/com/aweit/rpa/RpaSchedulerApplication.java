package com.aweit.rpa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class RpaSchedulerApplication {

    public static void main(String[] args) {
        SpringApplication.run(RpaSchedulerApplication.class, args);
    }
}
