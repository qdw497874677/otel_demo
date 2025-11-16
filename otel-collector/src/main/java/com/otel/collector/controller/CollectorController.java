package com.otel.collector.controller;

import com.otel.collector.service.OtlpReceiverService;
import com.otel.collector.service.OtelCollectorService;
import io.opentelemetry.proto.collector.trace.v1.ExportTraceServiceRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CollectorController {

    private static final Logger logger = LoggerFactory.getLogger(CollectorController.class);
    private final OtlpReceiverService otlpReceiverService;
    private final OtelCollectorService collectorService;

    @Autowired
    public CollectorController(OtlpReceiverService otlpReceiverService, OtelCollectorService collectorService) {
        this.otlpReceiverService = otlpReceiverService;
        this.collectorService = collectorService;
    }

    @PostMapping(value = "/traces", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<Map<String, String>>> receiveTracesJson(@RequestBody ExportTraceServiceRequest request) {
        logger.info("Receiving traces via JSON");

        return otlpReceiverService.receiveTraces(request)
                .map(v -> ResponseEntity.ok(createSuccessResponse("JSON")))
                .doOnSuccess(v -> logger.info("Traces received successfully via JSON"))
                .doOnError(error -> logger.error("Failed to receive traces via JSON", error))
                .onErrorReturn(ResponseEntity.badRequest().body(createErrorResponse("Failed to process traces")));
    }

    @PostMapping(value = "/v1/traces", consumes = MediaType.APPLICATION_PROTOBUF_VALUE)
    public Mono<ResponseEntity<Map<String, String>>> receiveTracesProto(@RequestBody ExportTraceServiceRequest request) {
        logger.info("Receiving traces via Protocol Buffers");

        return otlpReceiverService.receiveTraces(request)
                .map(v -> ResponseEntity.ok(createSuccessResponse("ProtoBuf")))
                .doOnSuccess(v -> logger.info("Traces received successfully via Protocol Buffers"))
                .doOnError(error -> logger.error("Failed to receive traces via Protocol Buffers", error))
                .onErrorReturn(ResponseEntity.badRequest().body(createErrorResponse("Failed to process traces")));
    }

    @GetMapping("/health")
    public Mono<ResponseEntity<Map<String, Object>>> health() {
        Map<String, Object> healthResponse = new HashMap<>();
        healthResponse.put("status", collectorService.isHealthy() ? "healthy" : "unhealthy");
        healthResponse.put("metrics", collectorService.getMetrics());

        return Mono.just(ResponseEntity.ok(healthResponse));
    }

    @GetMapping("/metrics")
    public Mono<ResponseEntity<Map<String, Object>>> metrics() {
        Map<String, Object> response = new HashMap<>();
        response.put("collector_metrics", collectorService.getMetrics());

        return Mono.just(ResponseEntity.ok(response));
    }

    private Map<String, String> createSuccessResponse(String format) {
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("format", format);
        response.put("message", "Traces received and processed");
        return response;
    }

    private Map<String, String> createErrorResponse(String error) {
        Map<String, String> response = new HashMap<>();
        response.put("status", "error");
        response.put("error", error);
        return response;
    }
}