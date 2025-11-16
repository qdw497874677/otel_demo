package com.otel.collector;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.otel.collector")
public class OtelCollectorApplication {
    public static void main(String[] args) {
        SpringApplication.run(OtelCollectorApplication.class, args);
    }
}