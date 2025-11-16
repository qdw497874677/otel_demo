package com.otel.storage.service;

import com.otel.storage.interfaces.StorageConfig;
import com.otel.storage.interfaces.TraceStorage;
import com.otel.storage.model.TraceQuery;
import com.otel.storage.model.TraceRecord;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class MemoryTraceStorage implements TraceStorage {

    private static final Logger logger = LoggerFactory.getLogger(MemoryTraceStorage.class);
    private final Tracer tracer;

    private final Map<String, TraceRecord> traceStore;
    private final Map<String, Set<String>> serviceToTraces;
    private final Map<String, Set<String>> spanNameToTraces;
    private final LinkedHashMap<String, Long> accessOrder;

    private int maxEntries;
    private long retentionTime;
    private boolean healthy = true;
    private ScheduledExecutorService cleanupExecutor;

    @Autowired
    public MemoryTraceStorage(OpenTelemetry openTelemetry) {
        this.tracer = openTelemetry.getTracer(MemoryTraceStorage.class.getName());
        this.traceStore = new ConcurrentHashMap<>();
        this.serviceToTraces = new ConcurrentHashMap<>();
        this.spanNameToTraces = new ConcurrentHashMap<>();
        this.accessOrder = new LinkedHashMap<String, Long>() {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Long> eldest) {
                return size() > maxEntries;
            }
        };

        this.maxEntries = 10000;
        this.retentionTime = 3600 * 1000;
        this.cleanupExecutor = Executors.newSingleThreadScheduledExecutor();

        startCleanupTask();
    }

    @Override
    public Mono<TraceRecord> store(TraceRecord traceRecord) {
        Span span = tracer.spanBuilder("storage-store")
                .setAttribute("storage.operation", "store")
                .setAttribute("trace.id", traceRecord.getTraceId())
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            return Mono.fromCallable(() -> {
                String key = traceRecord.getTraceId() + ":" + traceRecord.getSpanId();

                traceStore.put(key, traceRecord);
                accessOrder.put(key, System.currentTimeMillis());

                updateServiceIndex(traceRecord);
                updateSpanNameIndex(traceRecord);

                span.addEvent("trace-stored");
                logger.debug("Stored trace: {}", traceRecord);
                return traceRecord;
            })
            .doOnError(error -> {
                span.recordException(error);
                logger.error("Failed to store trace", error);
                healthy = false;
            })
            .doOnSuccess(v -> {
                healthy = true;
                span.end();
            });
        }
    }

    @Override
    public Mono<List<TraceRecord>> storeBatch(List<TraceRecord> traceRecords) {
        Span span = tracer.spanBuilder("storage-store-batch")
                .setAttribute("storage.operation", "store-batch")
                .setAttribute("batch.size", traceRecords.size())
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            return Mono.fromCallable(() -> {
                for (TraceRecord record : traceRecords) {
                    String key = record.getTraceId() + ":" + record.getSpanId();
                    traceStore.put(key, record);
                    accessOrder.put(key, System.currentTimeMillis());
                    updateServiceIndex(record);
                    updateSpanNameIndex(record);
                }

                span.addEvent("batch-stored");
                logger.info("Stored batch of {} traces", traceRecords.size());
                return traceRecords;
            })
            .doOnError(error -> {
                span.recordException(error);
                logger.error("Failed to store batch", error);
                healthy = false;
            })
            .doOnSuccess(v -> {
                healthy = true;
                span.end();
            });
        }
    }

    @Override
    public Flux<TraceRecord> query(TraceQuery query) {
        Span span = tracer.spanBuilder("storage-query")
                .setAttribute("storage.operation", "query")
                .setAttribute("query.limit", query.getLimit())
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            return Flux.fromIterable(traceStore.values())
                    .filter(record -> matchesQuery(record, query))
                    .skip(query.getOffset())
                    .take(query.getLimit())
                    .doOnNext(record -> span.addEvent("query-result"))
                    .doOnComplete(span::end)
                    .doOnError(error -> {
                        span.recordException(error);
                        span.end();
                    });
        }
    }

    @Override
    public Mono<TraceRecord> findById(String traceId) {
        Span span = tracer.spanBuilder("storage-find-by-id")
                .setAttribute("storage.operation", "find-by-id")
                .setAttribute("trace.id", traceId)
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            return Mono.fromCallable(() -> {
                TraceRecord result = traceStore.values().stream()
                        .filter(record -> record.getTraceId().equals(traceId))
                        .findFirst()
                        .orElse(null);

                if (result != null) {
                    String key = result.getTraceId() + ":" + result.getSpanId();
                    accessOrder.put(key, System.currentTimeMillis());
                }

                return result;
            })
            .doOnSuccess(v -> span.end())
            .doOnError(error -> {
                span.recordException(error);
                span.end();
            });
        }
    }

    @Override
    public Flux<TraceRecord> findByTimeRange(long startTime, long endTime) {
        return Flux.fromIterable(traceStore.values())
                .filter(record -> record.getStartTime() >= startTime && record.getStartTime() <= endTime);
    }

    @Override
    public Mono<Long> count() {
        return Mono.just((long) traceStore.size());
    }

    @Override
    public Mono<Void> clear() {
        return Mono.fromRunnable(() -> {
            traceStore.clear();
            serviceToTraces.clear();
            spanNameToTraces.clear();
            accessOrder.clear();
            logger.info("Storage cleared");
        });
    }

    @Override
    public boolean isHealthy() {
        return healthy;
    }

    @Override
    public void configure(StorageConfig config) {
        logger.info("Configuring memory storage with: {}", config.getName());

        Integer maxEntries = config.getProperty("max-entries", Integer.class);
        if (maxEntries != null) {
            this.maxEntries = maxEntries;
        }

        Long retentionTime = config.getProperty("retention-time", Long.class);
        if (retentionTime != null) {
            this.retentionTime = retentionTime;
        }

        logger.info("Memory storage configured - max entries: {}, retention: {}ms", this.maxEntries, this.retentionTime);
    }

    private void updateServiceIndex(TraceRecord record) {
        String serviceName = record.getResourceAttributes().get("service.name");
        if (serviceName != null) {
            serviceToTraces.computeIfAbsent(serviceName, k -> ConcurrentHashMap.newKeySet())
                    .add(record.getTraceId());
        }
    }

    private void updateSpanNameIndex(TraceRecord record) {
        spanNameToTraces.computeIfAbsent(record.getName(), k -> ConcurrentHashMap.newKeySet())
                .add(record.getTraceId());
    }

    private boolean matchesQuery(TraceRecord record, TraceQuery query) {
        if (query.getTraceId() != null && !query.getTraceId().equals(record.getTraceId())) {
            return false;
        }

        if (query.getServiceName() != null) {
            String serviceName = record.getResourceAttributes().get("service.name");
            if (!query.getServiceName().equals(serviceName)) {
                return false;
            }
        }

        if (query.getSpanName() != null && !query.getSpanName().equals(record.getName())) {
            return false;
        }

        if (query.getStartTimeMin() != null && record.getStartTime() < query.getStartTimeMin()) {
            return false;
        }

        if (query.getStartTimeMax() != null && record.getStartTime() > query.getStartTimeMax()) {
            return false;
        }

        if (query.getDurationMin() != null && record.getDuration() < query.getDurationMin()) {
            return false;
        }

        if (query.getDurationMax() != null && record.getDuration() > query.getDurationMax()) {
            return false;
        }

        for (Map.Entry<String, Object> entry : query.getAttributes().entrySet()) {
            Object recordValue = record.getAttributes().get(entry.getKey());
            if (!Objects.equals(entry.getValue(), recordValue)) {
                return false;
            }
        }

        return true;
    }

    private void startCleanupTask() {
        cleanupExecutor.scheduleAtFixedRate(() -> {
            try {
                long cutoffTime = System.currentTimeMillis() - retentionTime;
                List<String> toRemove = traceStore.entrySet().stream()
                        .filter(entry -> entry.getValue().getEndTime() < cutoffTime)
                        .map(Map.Entry::getKey)
                        .collect(Collectors.toList());

                toRemove.forEach(key -> {
                    TraceRecord record = traceStore.remove(key);
                    if (record != null) {
                        removeFromIndexes(record);
                    }
                });

                if (!toRemove.isEmpty()) {
                    logger.info("Cleaned up {} expired traces", toRemove.size());
                }
            } catch (Exception e) {
                logger.error("Error during cleanup", e);
            }
        }, 1, 1, TimeUnit.MINUTES);
    }

    private void removeFromIndexes(TraceRecord record) {
        String serviceName = record.getResourceAttributes().get("service.name");
        if (serviceName != null) {
            Set<String> traces = serviceToTraces.get(serviceName);
            if (traces != null) {
                traces.remove(record.getTraceId());
                if (traces.isEmpty()) {
                    serviceToTraces.remove(serviceName);
                }
            }
        }

        Set<String> traces = spanNameToTraces.get(record.getName());
        if (traces != null) {
            traces.remove(record.getTraceId());
            if (traces.isEmpty()) {
                spanNameToTraces.remove(record.getName());
            }
        }
    }

    public Map<String, Object> getStorageMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("total_traces", traceStore.size());
        metrics.put("max_entries", maxEntries);
        metrics.put("services_count", serviceToTraces.size());
        metrics.put("span_types_count", spanNameToTraces.size());
        metrics.put("retention_time_ms", retentionTime);
        metrics.put("healthy", healthy);
        return metrics;
    }
}