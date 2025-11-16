package com.otel.collector.service;

import com.otel.collector.interfaces.Collector;
import com.otel.collector.model.TraceData;
import io.opentelemetry.proto.collector.trace.v1.ExportTraceServiceRequest;
import io.opentelemetry.proto.trace.v1.ResourceSpans;
import io.opentelemetry.proto.trace.v1.ScopeSpans;
import io.opentelemetry.proto.trace.v1.Span;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class OtlpReceiverService {

    private static final Logger logger = LoggerFactory.getLogger(OtlpReceiverService.class);
    private final Collector collector;

    @Autowired
    public OtlpReceiverService(Collector collector) {
        this.collector = collector;
    }

    public Mono<Void> receiveTraces(ExportTraceServiceRequest request) {
        logger.info("Receiving {} resource spans", request.getResourceSpansCount());

        List<TraceData> traceDataList = new ArrayList<>();

        for (ResourceSpans resourceSpans : request.getResourceSpansList()) {
            Map<String, String> resourceAttributes = extractResourceAttributes(resourceSpans);

            for (ScopeSpans scopeSpans : resourceSpans.getScopeSpansList()) {
                for (Span protoSpan : scopeSpans.getSpansList()) {
                    TraceData traceData = convertToTraceData(protoSpan, resourceAttributes);
                    traceDataList.add(traceData);
                }
            }
        }

        return collector.receive(Flux.fromIterable(traceDataList))
                .doOnSuccess(v -> logger.info("Successfully processed {} trace data items", traceDataList.size()))
                .doOnError(error -> logger.error("Failed to process traces", error));
    }

    private Map<String, String> extractResourceAttributes(ResourceSpans resourceSpans) {
        Map<String, String> attributes = new HashMap<>();
        resourceSpans.getResource().getAttributesList().forEach(kv ->
                attributes.put(kv.getKey(), kv.getValue().getStringValue()));
        return attributes;
    }

    private TraceData convertToTraceData(Span protoSpan, Map<String, String> resourceAttributes) {
        TraceData traceData = new TraceData();

        traceData.setTraceId(bytesToHex(protoSpan.getTraceId().toByteArray()));
        traceData.setSpanId(bytesToHex(protoSpan.getSpanId().toByteArray()));
        traceData.setParentSpanId(bytesToHex(protoSpan.getParentSpanId().toByteArray()));
        traceData.setName(protoSpan.getName());
        traceData.setStartTime(protoSpan.getStartTimeUnixNano() / 1_000_000);
        traceData.setEndTime(protoSpan.getEndTimeUnixNano() / 1_000_000);
        traceData.setKind(protoSpan.getKind());
        traceData.setStatus(protoSpan.getStatus());
        traceData.setResourceAttributes(resourceAttributes);

        Map<String, Object> attributes = new HashMap<>();
        protoSpan.getAttributesList().forEach(kv -> {
            switch (kv.getValue().getValueCase()) {
                case STRING_VALUE:
                    attributes.put(kv.getKey(), kv.getValue().getStringValue());
                    break;
                case INT_VALUE:
                    attributes.put(kv.getKey(), kv.getValue().getIntValue());
                    break;
                case DOUBLE_VALUE:
                    attributes.put(kv.getKey(), kv.getValue().getDoubleValue());
                    break;
                case BOOL_VALUE:
                    attributes.put(kv.getKey(), kv.getValue().getBoolValue());
                    break;
            }
        });
        traceData.setAttributes(attributes);

        return traceData;
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}