package com.loanengine;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class LoanEngineApplication {
    public static void main(String[] args) {
        SpringApplication.run(LoanEngineApplication.class, args);
    }
}
