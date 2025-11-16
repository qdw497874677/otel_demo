package com.otel.collector.service;

import com.otel.collector.model.TraceData;
import reactor.core.publisher.Flux;

public interface DataProcessor {

    Flux<TraceData> process(Flux<TraceData> traceData);

    boolean isHealthy();

    void configure(String config);
}