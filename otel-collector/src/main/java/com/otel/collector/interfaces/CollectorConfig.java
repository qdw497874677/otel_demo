package com.otel.collector.interfaces;

import java.util.Map;

public class CollectorConfig {
    private String name;
    private String endpoint;
    private Map<String, Object> properties;

    public CollectorConfig() {}

    public CollectorConfig(String name, String endpoint) {
        this.name = name;
        this.endpoint = endpoint;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public Map<String, Object> getProperties() {
        return properties;
    }

    public void setProperties(Map<String, Object> properties) {
        this.properties = properties;
    }

    @SuppressWarnings("unchecked")
    public <T> T getProperty(String key, Class<T> type) {
        if (properties != null && properties.containsKey(key)) {
            Object value = properties.get(key);
            if (type.isInstance(value)) {
                return (T) value;
            }
        }
        return null;
    }
}