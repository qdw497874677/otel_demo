package com.otel.storage.controller;

import com.otel.collector.model.TraceData;
import com.otel.storage.interfaces.TraceStorage;
import com.otel.storage.model.TraceQuery;
import com.otel.storage.model.TraceRecord;
import com.otel.storage.service.MemoryTraceStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class StorageController {

    private static final Logger logger = LoggerFactory.getLogger(StorageController.class);
    private final TraceStorage traceStorage;
    private final MemoryTraceStorage memoryTraceStorage;

    @Autowired
    public StorageController(TraceStorage traceStorage, MemoryTraceStorage memoryTraceStorage) {
        this.traceStorage = traceStorage;
        this.memoryTraceStorage = memoryTraceStorage;
    }

    @PostMapping("/traces")
    public Mono<ResponseEntity<Map<String, String>>> storeTraces(@RequestBody List<TraceData> traceDataList) {
        logger.info("Storing {} trace data items", traceDataList.size());

        List<TraceRecord> traceRecords = traceDataList.stream()
                .map(this::convertToTraceRecord)
                .collect(Collectors.toList());

        return traceStorage.storeBatch(traceRecords)
                .map(records -> {
                    Map<String, String> response = new HashMap<>();
                    response.put("status", "success");
                    response.put("message", "Stored " + records.size() + " traces");
                    return ResponseEntity.ok(response);
                })
                .doOnSuccess(v -> logger.info("Successfully stored {} traces", traceRecords.size()))
                .doOnError(error -> logger.error("Failed to store traces", error))
                .onErrorReturn(ResponseEntity.badRequest().body(createErrorResponse("Failed to store traces")));
    }

    @GetMapping("/traces")
    public Flux<TraceRecord> queryTraces(
            @RequestParam(required = false) String traceId,
            @RequestParam(required = false) String serviceName,
            @RequestParam(required = false) String spanName,
            @RequestParam(required = false) Long startTimeMin,
            @RequestParam(required = false) Long startTimeMax,
            @RequestParam(required = false) Long durationMin,
            @RequestParam(required = false) Long durationMax,
            @RequestParam(defaultValue = "100") int limit,
            @RequestParam(defaultValue = "0") int offset) {

        TraceQuery query = TraceQuery.builder()
                .traceId(traceId)
                .serviceName(serviceName)
                .spanName(spanName)
                .timeRange(startTimeMin, startTimeMax)
                .durationRange(durationMin, durationMax)
                .limit(limit)
                .offset(offset)
                .build();

        logger.info("Querying traces with: {}", query);

        return traceStorage.query(query)
                .doOnComplete(() -> logger.info("Trace query completed"));
    }

    @GetMapping("/traces/{traceId}")
    public Mono<ResponseEntity<TraceRecord>> getTraceById(@PathVariable String traceId) {
        logger.info("Getting trace by ID: {}", traceId);

        return traceStorage.findById(traceId)
                .map(record -> ResponseEntity.ok(record))
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @GetMapping("/traces/time-range")
    public Flux<TraceRecord> getTracesByTimeRange(
            @RequestParam long startTime,
            @RequestParam long endTime) {

        logger.info("Getting traces in time range: {} - {}", startTime, endTime);

        return traceStorage.findByTimeRange(startTime, endTime);
    }

    @GetMapping("/traces/count")
    public Mono<ResponseEntity<Map<String, Long>>> getTraceCount() {
        return traceStorage.count()
                .map(count -> {
                    Map<String, Long> response = new HashMap<>();
                    response.put("count", count);
                    return ResponseEntity.ok(response);
                });
    }

    @GetMapping("/traces/search")
    public Flux<TraceRecord> searchTraces(@RequestBody TraceQuery query) {
        logger.info("Searching traces with custom query: {}", query);

        return traceStorage.query(query);
    }

    @DeleteMapping("/traces")
    public Mono<ResponseEntity<Map<String, String>>> clearAllTraces() {
        logger.warn("Clearing all traces from storage");

        return traceStorage.clear()
                .map(v -> {
                    Map<String, String> response = new HashMap<>();
                    response.put("status", "success");
                    response.put("message", "All traces cleared");
                    return ResponseEntity.ok(response);
                });
    }

    @GetMapping("/health")
    public Mono<ResponseEntity<Map<String, Object>>> health() {
        Map<String, Object> healthResponse = new HashMap<>();
        healthResponse.put("status", traceStorage.isHealthy() ? "healthy" : "unhealthy");
        healthResponse.put("storage_metrics", memoryTraceStorage.getStorageMetrics());

        return Mono.just(ResponseEntity.ok(healthResponse));
    }

    @GetMapping("/metrics")
    public Mono<ResponseEntity<Map<String, Object>>> metrics() {
        Map<String, Object> response = new HashMap<>();
        response.put("storage_metrics", memoryTraceStorage.getStorageMetrics());

        return Mono.just(ResponseEntity.ok(response));
    }

    private TraceRecord convertToTraceRecord(TraceData traceData) {
        TraceRecord record = new TraceRecord();
        record.setTraceId(traceData.getTraceId());
        record.setSpanId(traceData.getSpanId());
        record.setParentSpanId(traceData.getParentSpanId());
        record.setName(traceData.getName());
        record.setStartTime(traceData.getStartTime());
        record.setEndTime(traceData.getEndTime());
        record.setKind(traceData.getKind() != null ? traceData.getKind().name() : null);
        record.setStatus(traceData.getStatus() != null ? traceData.getStatus().name() : null);
        record.setAttributes(traceData.getAttributes());
        record.setResourceAttributes(traceData.getResourceAttributes());
        return record;
    }

    private Map<String, String> createErrorResponse(String error) {
        Map<String, String> response = new HashMap<>();
        response.put("status", "error");
        response.put("error", error);
        return response;
    }
}