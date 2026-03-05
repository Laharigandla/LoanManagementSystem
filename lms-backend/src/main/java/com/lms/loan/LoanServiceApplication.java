package com.lms.loan;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
//import org.springframework.boot.webmvc.autoconfigure.WebMvcAutoConfiguration;
//import org.springframework.context.annotation.Import;
//resolved1
@SpringBootApplication
@EnableScheduling

public class LoanServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(LoanServiceApplication.class, args);
    }
}
