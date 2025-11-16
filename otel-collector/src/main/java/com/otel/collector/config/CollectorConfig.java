package com.otel.collector.config;

import com.otel.collector.exporter.StorageExporter;
import com.otel.collector.interfaces.CollectorConfig;
import com.otel.collector.processor.BatchProcessor;
import com.otel.collector.service.DataExporter;
import com.otel.collector.service.DataProcessor;
import com.otel.collector.service.OtelCollectorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class CollectorConfig {

    private static final Logger logger = LoggerFactory.getLogger(CollectorConfig.class);

    @Value("${collector.config.receivers.otlp.endpoint:0.0.0.0:4317}")
    private String otlpEndpoint;

    @Value("${collector.config.processors.batch.timeout:200ms}")
    private String batchTimeout;

    @Value("${collector.config.processors.batch.send_batch_size:1024}")
    private int batchSendSize;

    @Value("${collector.config.exporters.storage.endpoint:http://localhost:8082}")
    private String storageEndpoint;

    @Bean
    public CollectorConfig collectorConfig() {
        Map<String, Object> properties = new HashMap<>();
        properties.put("otlp.endpoint", otlpEndpoint);
        properties.put("batch.timeout", batchTimeout);
        properties.put("batch.size", batchSendSize);
        properties.put("storage.endpoint", storageEndpoint);

        CollectorConfig config = new CollectorConfig();
        config.setName("otel-collector");
        config.setEndpoint(otlpEndpoint);
        config.setProperties(properties);

        return config;
    }

    @Bean
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }

    @Autowired
    public void configureCollector(OtelCollectorService collectorService,
                                  BatchProcessor batchProcessor,
                                  StorageExporter storageExporter,
                                  CollectorConfig config) {
        logger.info("Configuring OTel Collector with processors and exporters");

        batchProcessor.setBatchSize(batchSendSize);
        batchProcessor.setTimeout(Duration.ofMillis(Long.parseLong(batchTimeout.replace("ms", ""))));

        storageExporter.configure(storageEndpoint);

        collectorService.addProcessor(batchProcessor);
        collectorService.addExporter(storageExporter);
        collectorService.configure(config);

        logger.info("Collector configuration completed");
    }
}