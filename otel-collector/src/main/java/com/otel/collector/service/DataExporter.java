package com.otel.collector.service;

import com.otel.collector.model.TraceData;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface DataExporter {

    Mono<Void> export(Flux<TraceData> traceData);

    boolean isHealthy();

    void configure(String endpoint);
}