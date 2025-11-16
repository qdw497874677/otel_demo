package com.otel.storage.interfaces;

import java.util.Map;

public class StorageConfig {
    private String name;
    private String type;
    private Map<String, Object> properties;

    public StorageConfig() {}

    public StorageConfig(String name, String type) {
        this.name = name;
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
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