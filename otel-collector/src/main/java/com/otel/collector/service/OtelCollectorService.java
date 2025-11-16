package com.otel.collector.service;

import com.otel.collector.interfaces.Collector;
import com.otel.collector.interfaces.CollectorConfig;
import com.otel.collector.model.TraceData;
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

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OtelCollectorService implements Collector {

    private static final Logger logger = LoggerFactory.getLogger(OtelCollectorService.class);
    private final Tracer tracer;
    private final List<DataProcessor> processors;
    private final List<DataExporter> exporters;
    private CollectorConfig config;
    private final ConcurrentHashMap<String, Object> metrics;

    @Autowired
    public OtelCollectorService(OpenTelemetry openTelemetry) {
        this.tracer = openTelemetry.getTracer(OtelCollectorService.class.getName());
        this.processors = new ArrayList<>();
        this.exporters = new ArrayList<>();
        this.metrics = new ConcurrentHashMap<>();
        initializeMetrics();
    }

    @Override
    public Mono<Void> receive(Flux<TraceData> traceData) {
        Span span = tracer.spanBuilder("collector-receive")
                .setAttribute("collector.operation", "receive")
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            return traceData
                    .doOnNext(data -> {
                        span.addEvent("trace-data-received");
                        updateMetrics("traces_received", 1);
                        logger.debug("Received trace: {}", data);
                    })
                    .transform(this::process)
                    .compose(this::export)
                    .doOnSuccess(v -> {
                        span.setAttribute("collector.traces.processed", getMetric("traces_processed"));
                        span.end();
                        logger.info("Successfully processed and exported traces");
                    })
                    .doOnError(error -> {
                        span.recordException(error);
                        span.end();
                        logger.error("Failed to receive traces", error);
                        updateMetrics("errors", 1);
                    });
        }
    }

    @Override
    public Flux<TraceData> process(Flux<TraceData> traceData) {
        Span span = tracer.spanBuilder("collector-process")
                .setAttribute("collector.operation", "process")
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            Flux<TraceData> processed = traceData;

            for (DataProcessor processor : processors) {
                processed = processor.process(processed);
            }

            return processed
                    .doOnNext(data -> {
                        span.addEvent("trace-data-processed");
                        updateMetrics("traces_processed", 1);
                    })
                    .doOnComplete(span::end)
                    .doOnError(error -> {
                        span.recordException(error);
                        span.end();
                    });
        }
    }

    @Override
    public Mono<Void> export(Flux<TraceData> processedData) {
        Span span = tracer.spanBuilder("collector-export")
                .setAttribute("collector.operation", "export")
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            return Flux.fromIterable(exporters)
                    .flatMap(exporter -> {
                        span.addEvent("exporting-to-" + exporter.getClass().getSimpleName());
                        return exporter.export(processedData);
                    })
                    .doOnNext(data -> updateMetrics("traces_exported", 1))
                    .then()
                    .doOnSuccess(v -> {
                        span.setAttribute("collector.traces.exported", getMetric("traces_exported"));
                        span.end();
                    })
                    .doOnError(error -> {
                        span.recordException(error);
                        span.end();
                        updateMetrics("errors", 1);
                    });
        }
    }

    @Override
    public boolean isHealthy() {
        return processors.stream().allMatch(DataProcessor::isHealthy) &&
               exporters.stream().allMatch(DataExporter::isHealthy);
    }

    @Override
    public void configure(CollectorConfig config) {
        this.config = config;
        logger.info("Configuring collector with: {}", config.getName());
    }

    public void addProcessor(DataProcessor processor) {
        processors.add(processor);
        logger.info("Added processor: {}", processor.getClass().getSimpleName());
    }

    public void addExporter(DataExporter exporter) {
        exporters.add(exporter);
        logger.info("Added exporter: {}", exporter.getClass().getSimpleName());
    }

    private void initializeMetrics() {
        metrics.put("traces_received", 0L);
        metrics.put("traces_processed", 0L);
        metrics.put("traces_exported", 0L);
        metrics.put("errors", 0L);
    }

    private void updateMetrics(String key, long value) {
        metrics.merge(key, value, Long::sum);
    }

    private long getMetric(String key) {
        return (Long) metrics.getOrDefault(key, 0L);
    }

    public ConcurrentHashMap<String, Object> getMetrics() {
        return metrics;
    }
}