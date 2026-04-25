package com.finai.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class FinancialIntelligenceApplication {

    public static void main(String[] args) {
        SpringApplication.run(FinancialIntelligenceApplication.class, args);
    }
}
