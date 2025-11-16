package com.otel.collector.exporter;

import com.otel.collector.model.TraceData;
import com.otel.collector.service.DataExporter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class StorageExporter implements DataExporter {

    private static final Logger logger = LoggerFactory.getLogger(StorageExporter.class);
    private final WebClient webClient;
    private String storageEndpoint = "http://localhost:8082";
    private boolean healthy = true;

    @Autowired
    public StorageExporter(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    @Override
    public Mono<Void> export(Flux<TraceData> traceData) {
        logger.info("Exporting traces to storage at: {}", storageEndpoint);

        return traceData
                .collectList()
                .flatMap(traces -> webClient.post()
                        .uri(storageEndpoint + "/api/traces")
                        .bodyValue(traces)
                        .retrieve()
                        .bodyToMono(Void.class))
                .doOnSuccess(v -> {
                    logger.info("Successfully exported traces to storage");
                    healthy = true;
                })
                .doOnError(error -> {
                    logger.error("Failed to export traces to storage", error);
                    healthy = false;
                })
                .onErrorResume(error -> {
                    logger.warn("Storage unavailable, falling back to logging");
                    return logTraces(traceData);
                });
    }

    private Mono<Void> logTraces(Flux<TraceData> traceData) {
        return traceData
                .doOnNext(trace -> logger.info("Fallback log trace: {}", trace))
                .then();
    }

    @Override
    public boolean isHealthy() {
        return healthy;
    }

    @Override
    public void configure(String endpoint) {
        this.storageEndpoint = endpoint;
        logger.info("Configured storage exporter with endpoint: {}", endpoint);
    }
}