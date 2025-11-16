package com.otel.collector.model;

import io.opentelemetry.proto.trace.v1.Span;
import java.util.Map;

public class TraceData {
    private String traceId;
    private String spanId;
    private String parentSpanId;
    private String name;
    private long startTime;
    private long endTime;
    private Span.Kind kind;
    private Span.Status status;
    private Map<String, Object> attributes;
    private Map<String, String> resourceAttributes;

    public TraceData() {}

    public TraceData(String traceId, String spanId, String name) {
        this.traceId = traceId;
        this.spanId = spanId;
        this.name = name;
        this.startTime = System.currentTimeMillis();
        this.endTime = System.currentTimeMillis();
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public String getSpanId() {
        return spanId;
    }

    public void setSpanId(String spanId) {
        this.spanId = spanId;
    }

    public String getParentSpanId() {
        return parentSpanId;
    }

    public void setParentSpanId(String parentSpanId) {
        this.parentSpanId = parentSpanId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public long getStartTime() {
        return startTime;
    }

    public void setStartTime(long startTime) {
        this.startTime = startTime;
    }

    public long getEndTime() {
        return endTime;
    }

    public void setEndTime(long endTime) {
        this.endTime = endTime;
    }

    public Span.Kind getKind() {
        return kind;
    }

    public void setKind(Span.Kind kind) {
        this.kind = kind;
    }

    public Span.Status getStatus() {
        return status;
    }

    public void setStatus(Span.Status status) {
        this.status = status;
    }

    public Map<String, Object> getAttributes() {
        return attributes;
    }

    public void setAttributes(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    public Map<String, String> getResourceAttributes() {
        return resourceAttributes;
    }

    public void setResourceAttributes(Map<String, String> resourceAttributes) {
        this.resourceAttributes = resourceAttributes;
    }

    public long getDuration() {
        return endTime - startTime;
    }

    @Override
    public String toString() {
        return "TraceData{" +
                "traceId='" + traceId + '\'' +
                ", spanId='" + spanId + '\'' +
                ", name='" + name + '\'' +
                ", duration=" + getDuration() +
                '}';
    }
}