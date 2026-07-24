package org.example.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "org.example")
public class CrapsApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(CrapsApiApplication.class, args);
    }
}
