package com.otel.storage.config;

import com.otel.storage.interfaces.StorageConfig;
import com.otel.storage.service.MemoryTraceStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class StorageBackendConfig {

    private static final Logger logger = LoggerFactory.getLogger(StorageBackendConfig.class);

    @Value("${storage.config.max-entries:10000}")
    private int maxEntries;

    @Value("${storage.config.cleanup-interval:60s}")
    private String cleanupInterval;

    @Value("${storage.config.retention-time:3600s}")
    private String retentionTime;

    @Bean
    public StorageConfig storageConfig() {
        Map<String, Object> properties = new HashMap<>();
        properties.put("max-entries", maxEntries);
        properties.put("cleanup-interval", cleanupInterval);
        properties.put("retention-time", parseRetentionTime(retentionTime));

        StorageConfig config = new StorageConfig();
        config.setName("memory-storage");
        config.setType("memory");
        config.setProperties(properties);

        return config;
    }

    @Autowired
    public void configureStorage(MemoryTraceStorage traceStorage, StorageConfig config) {
        logger.info("Configuring OTel Storage backend");

        traceStorage.configure(config);

        logger.info("Storage configuration completed - max entries: {}, retention: {}s",
                   maxEntries, parseRetentionTime(retentionTime) / 1000);
    }

    private long parseRetentionTime(String retentionTime) {
        if (retentionTime.endsWith("s")) {
            return Long.parseLong(retentionTime.replace("s", "")) * 1000;
        } else if (retentionTime.endsWith("ms")) {
            return Long.parseLong(retentionTime.replace("ms", ""));
        } else {
            return Long.parseLong(retentionTime);
        }
    }
}