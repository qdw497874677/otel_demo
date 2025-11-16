package com.otel.storage.model;

import java.util.HashMap;
import java.util.Map;

public class TraceQuery {
    private String traceId;
    private String serviceName;
    private String spanName;
    private Long startTimeMin;
    private Long startTimeMax;
    private Long durationMin;
    private Long durationMax;
    private Map<String, Object> attributes;
    private int limit;
    private int offset;

    public TraceQuery() {
        this.attributes = new HashMap<>();
        this.limit = 100;
        this.offset = 0;
    }

    public static TraceQuery builder() {
        return new TraceQuery();
    }

    public TraceQuery traceId(String traceId) {
        this.traceId = traceId;
        return this;
    }

    public TraceQuery serviceName(String serviceName) {
        this.serviceName = serviceName;
        return this;
    }

    public TraceQuery spanName(String spanName) {
        this.spanName = spanName;
        return this;
    }

    public TraceQuery timeRange(Long startTimeMin, Long startTimeMax) {
        this.startTimeMin = startTimeMin;
        this.startTimeMax = startTimeMax;
        return this;
    }

    public TraceQuery durationRange(Long durationMin, Long durationMax) {
        this.durationMin = durationMin;
        this.durationMax = durationMax;
        return this;
    }

    public TraceQuery attribute(String key, Object value) {
        this.attributes.put(key, value);
        return this;
    }

    public TraceQuery limit(int limit) {
        this.limit = limit;
        return this;
    }

    public TraceQuery offset(int offset) {
        this.offset = offset;
        return this;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getSpanName() {
        return spanName;
    }

    public void setSpanName(String spanName) {
        this.spanName = spanName;
    }

    public Long getStartTimeMin() {
        return startTimeMin;
    }

    public void setStartTimeMin(Long startTimeMin) {
        this.startTimeMin = startTimeMin;
    }

    public Long getStartTimeMax() {
        return startTimeMax;
    }

    public void setStartTimeMax(Long startTimeMax) {
        this.startTimeMax = startTimeMax;
    }

    public Long getDurationMin() {
        return durationMin;
    }

    public void setDurationMin(Long durationMin) {
        this.durationMin = durationMin;
    }

    public Long getDurationMax() {
        return durationMax;
    }

    public void setDurationMax(Long durationMax) {
        this.durationMax = durationMax;
    }

    public Map<String, Object> getAttributes() {
        return attributes;
    }

    public void setAttributes(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    public int getLimit() {
        return limit;
    }

    public void setLimit(int limit) {
        this.limit = limit;
    }

    public int getOffset() {
        return offset;
    }

    public void setOffset(int offset) {
        this.offset = offset;
    }

    @Override
    public String toString() {
        return "TraceQuery{" +
                "traceId='" + traceId + '\'' +
                ", serviceName='" + serviceName + '\'' +
                ", spanName='" + spanName + '\'' +
                ", limit=" + limit +
                ", offset=" + offset +
                '}';
    }
}