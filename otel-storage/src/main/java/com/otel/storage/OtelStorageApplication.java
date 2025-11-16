package com.otel.storage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.otel.storage")
public class OtelStorageApplication {
    public static void main(String[] args) {
        SpringApplication.run(OtelStorageApplication.class, args);
    }
}