package com.example.credit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** 信贷系统启动类。 */
@EnableScheduling
@SpringBootApplication
public class CreditApplication {

    public static void main(String[] args) {
        SpringApplication.run(com.example.credit.CreditApplication.class, args);
    }
}
