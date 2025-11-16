package com.otel.collector.processor;

import com.otel.collector.model.TraceData;
import com.otel.collector.service.DataProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.List;

@Component
public class BatchProcessor implements DataProcessor {

    private static final Logger logger = LoggerFactory.getLogger(BatchProcessor.class);
    private int batchSize = 1024;
    private Duration timeout = Duration.ofMillis(200);
    private boolean healthy = true;

    @Override
    public Flux<TraceData> process(Flux<TraceData> traceData) {
        logger.debug("Processing traces in batches of size {}, timeout: {}", batchSize, timeout);

        return traceData
                .buffer(batchSize, timeout)
                .flatMap(Flux::fromIterable)
                .doOnNext(data -> logger.debug("Processed trace in batch: {}", data))
                .doOnError(error -> {
                    logger.error("Batch processing error", error);
                    healthy = false;
                })
                .doOnComplete(() -> {
                    logger.debug("Batch processing completed");
                    healthy = true;
                });
    }

    @Override
    public boolean isHealthy() {
        return healthy;
    }

    @Override
    public void configure(String config) {
        logger.info("Configuring batch processor with: {}", config);
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public void setTimeout(Duration timeout) {
        this.timeout = timeout;
    }
}