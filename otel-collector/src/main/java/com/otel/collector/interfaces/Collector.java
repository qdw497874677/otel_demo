package com.otel.collector.interfaces;

import com.otel.collector.model.TraceData;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface Collector {

    Mono<Void> receive(Flux<TraceData> traceData);

    Flux<TraceData> process(Flux<TraceData> traceData);

    Mono<Void> export(Flux<TraceData> processedData);

    boolean isHealthy();

    void configure(CollectorConfig config);
}