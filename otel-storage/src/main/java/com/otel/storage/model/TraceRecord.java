package com.otel.storage.model;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class TraceRecord {
    private String traceId;
    private String spanId;
    private String parentSpanId;
    private String name;
    private long startTime;
    private long endTime;
    private String kind;
    private String status;
    private Map<String, Object> attributes;
    private Map<String, String> resourceAttributes;
    private Instant storedAt;

    public TraceRecord() {
        this.attributes = new HashMap<>();
        this.resourceAttributes = new HashMap<>();
        this.storedAt = Instant.now();
    }

    public TraceRecord(String traceId, String spanId, String name) {
        this();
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

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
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

    public Instant getStoredAt() {
        return storedAt;
    }

    public void setStoredAt(Instant storedAt) {
        this.storedAt = storedAt;
    }

    public long getDuration() {
        return endTime - startTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TraceRecord that = (TraceRecord) o;
        return Objects.equals(traceId, that.traceId) &&
               Objects.equals(spanId, that.spanId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(traceId, spanId);
    }

    @Override
    public String toString() {
        return "TraceRecord{" +
                "traceId='" + traceId + '\'' +
                ", spanId='" + spanId + '\'' +
                ", name='" + name + '\'' +
                ", duration=" + getDuration() +
                ", storedAt=" + storedAt +
                '}';
    }
}