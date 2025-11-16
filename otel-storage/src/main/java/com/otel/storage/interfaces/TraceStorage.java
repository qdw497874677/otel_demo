package com.otel.storage.interfaces;

import com.otel.storage.model.TraceQuery;
import com.otel.storage.model.TraceRecord;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface TraceStorage {

    Mono<TraceRecord> store(TraceRecord traceRecord);

    Mono<List<TraceRecord>> storeBatch(List<TraceRecord> traceRecords);

    Flux<TraceRecord> query(TraceQuery query);

    Mono<TraceRecord> findById(String traceId);

    Flux<TraceRecord> findByTimeRange(long startTime, long endTime);

    Mono<Long> count();

    Mono<Void> clear();

    boolean isHealthy();

    void configure(StorageConfig config);
}