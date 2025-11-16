# 项目中的抽象接口设计

按照 Linus 的"好品味"标准，我们在收集器和后端存储的设计中实现了清晰的抽象层次，遵循简洁、实用、可扩展的原则。

## 一、收集器抽象接口

### 1. 核心收集器接口 (`Collector`)

```java
public interface Collector {
    // 数据接收 - 从外部系统接收追踪数据
    Mono<Void> receive(Flux<TraceData> traceData);

    // 数据处理 - 对接收的数据进行转换和增强
    Flux<TraceData> process(Flux<TraceData> traceData);

    // 数据导出 - 将处理后的数据发送到后端存储
    Mono<Void> export(Flux<TraceData> processedData);

    // 健康检查 - 监控收集器运行状态
    boolean isHealthy();

    // 配置管理 - 动态配置收集器参数
    void configure(CollectorConfig config);
}
```

**设计原则**:
- **单一职责**: 每个方法只负责一个明确的功能
- **响应式编程**: 使用 `Flux` 和 `Mono` 处理流式数据
- **可配置性**: 通过 `CollectorConfig` 实现配置注入

### 2. 数据处理器接口 (`DataProcessor`)

```java
public interface DataProcessor {
    // 数据处理 - 对流数据进行转换
    Flux<TraceData> process(Flux<TraceData> traceData);

    // 健康检查 - 监控处理器状态
    boolean isHealthy();

    // 配置管理 - 简单的字符串配置
    void configure(String config);
}
```

**设计理念**:
- **插件化**: 处理器可以作为插件动态添加
- **链式处理**: 多个处理器可以串联使用
- **轻量配置**: 使用简单的字符串配置降低复杂度

### 3. 数据导出器接口 (`DataExporter`)

```java
public interface DataExporter {
    // 数据导出 - 将数据发送到外部系统
    Mono<Void> export(Flux<TraceData> traceData);

    // 健康检查 - 监控导出器状态
    boolean isHealthy();

    // 配置管理 - 端点配置
    void configure(String endpoint);
}
```

**设计要点**:
- **解耦设计**: 导出器与具体的存储系统解耦
- **故障恢复**: 导出失败时可以降级处理
- **多目标支持**: 可以同时向多个目标导出

### 4. 收集器配置 (`CollectorConfig`)

```java
public class CollectorConfig {
    private String name;                    // 收集器名称
    private String endpoint;                 // 服务端点
    private Map<String, Object> properties; // 扩展属性

    // 泛型属性获取 - 类型安全的配置访问
    public <T> T getProperty(String key, Class<T> type);
}
```

**配置设计原则**:
- **类型安全**: 泛型方法避免类型转换错误
- **扩展性**: `Map` 结构支持任意配置属性
- **向后兼容**: 新增属性不会破坏现有配置

## 二、存储后端抽象接口

### 1. 核心存储接口 (`TraceStorage`)

```java
public interface TraceStorage {
    // 单条存储 - 存储单个追踪记录
    Mono<TraceRecord> store(TraceRecord traceRecord);

    // 批量存储 - 高效存储多条记录
    Mono<List<TraceRecord>> storeBatch(List<TraceRecord> traceRecords);

    // 查询接口 - 灵活查询支持
    Flux<TraceRecord> query(TraceQuery query);

    // 快速查询 - 常用查询方法
    Mono<TraceRecord> findById(String traceId);
    Flux<TraceRecord> findByTimeRange(long startTime, long endTime);

    // 管理接口 - 计数和清理
    Mono<Long> count();
    Mono<Void> clear();

    // 监控和配置
    boolean isHealthy();
    void configure(StorageConfig config);
}
```

**存储接口特点**:
- **批量优化**: `storeBatch` 提高存储效率
- **查询灵活**: 支持复杂查询和快速查询
- **管理功能**: 提供计数和清理操作
- **监控集成**: 内置健康检查和配置管理

### 2. 存储配置 (`StorageConfig`)

```java
public class StorageConfig {
    private String name;                    // 存储名称
    private String type;                    // 存储类型
    private Map<String, Object> properties; // 存储属性

    // 类型安全的属性访问
    public <T> T getProperty(String key, Class<T> type);
}
```

**存储配置特点**:
- **多存储支持**: 通过 `type` 区分不同存储实现
- **参数化配置**: 通过 `properties` 支持各种存储参数
- **类型安全**: 泛型方法确保配置值类型正确

## 三、抽象设计的优势

### 1. 可扩展性

```java
// 添加新的处理器
@Component
public class FilterProcessor implements DataProcessor {
    @Override
    public Flux<TraceData> process(Flux<TraceData> traceData) {
        return traceData.filter(this::shouldKeep);
    }
}

// 添加新的导出器
@Component
public class KafkaExporter implements DataExporter {
    @Override
    public Mono<Void> export(Flux<TraceData> traceData) {
        return traceData.flatMap(this::sendToKafka).then();
    }
}
```

### 2. 可测试性

```java
// Mock 实现用于测试
@Test
public void testCollectorWithMockStorage() {
    TraceStorage mockStorage = mock(TraceStorage.class);
    when(mockStorage.store(any())).thenReturn(Mono.empty());

    // 测试收集器逻辑
    collector.export(testData);
}
```

### 3. 配置灵活性

```java
// 动态配置不同的实现
@Bean
public DataExporter createExporter(CollectorConfig config) {
    String type = config.getProperty("exporter.type", String.class);
    switch (type) {
        case "http": return new HttpExporter();
        case "kafka": return new KafkaExporter();
        default: return new LoggingExporter();
    }
}
```

## 四、实现示例

### 1. 内存存储实现

```java
@Service
public class MemoryTraceStorage implements TraceStorage {
    private final ConcurrentHashMap<String, TraceRecord> store;
    private final LinkedHashMap<String, Long> lruCache;

    @Override
    public Mono<TraceRecord> store(TraceRecord record) {
        return Mono.fromCallable(() -> {
            String key = record.getTraceId() + ":" + record.getSpanId();
            store.put(key, record);
            lruCache.put(key, System.currentTimeMillis());
            return record;
        });
    }

    @Override
    public Flux<TraceRecord> query(TraceQuery query) {
        return Flux.fromIterable(store.values())
                .filter(record -> matchesQuery(record, query));
    }
}
```

### 2. 批处理器实现

```java
@Component
public class BatchProcessor implements DataProcessor {
    private int batchSize = 1024;
    private Duration timeout = Duration.ofMillis(200);

    @Override
    public Flux<TraceData> process(Flux<TraceData> traceData) {
        return traceData
                .buffer(batchSize, timeout)  // 批处理
                .flatMap(Flux::fromIterable)  // 扁平化
                .onBackpressureBuffer();      // 背压控制
    }
}
```

### 3. 存储导出器实现

```java
@Component
public class StorageExporter implements DataExporter {
    private final WebClient webClient;
    private String storageEndpoint;

    @Override
    public Mono<Void> export(Flux<TraceData> traceData) {
        return traceData
                .collectList()
                .flatMap(traces -> webClient.post()
                        .uri(storageEndpoint + "/api/traces")
                        .bodyValue(traces)
                        .retrieve()
                        .bodyToMono(Void.class))
                .onErrorResume(error -> {
                    // 降级处理：存储不可用时记录日志
                    return traceData.doOnNext(trace ->
                        log.warn("Storage unavailable, falling back to logging: {}", trace)).then();
                });
    }
}
```

## 五、设计原则总结

按照 Linus 的工程哲学，这些抽象设计体现了：

### 1. "好品味"原则
- **消除特殊情况**: 统一的接口设计，没有特殊处理逻辑
- **数据结构优先**: 清晰的数据模型驱动接口设计
- **简洁实现**: 每个接口职责明确，不包含冗余方法

### 2. 实用主义原则
- **解决实际问题**: 针对分布式追踪的具体需求设计
- **不过度设计**: 接口精简，避免过度抽象
- **易于使用**: 提供常用的便捷方法

### 3. 可维护性原则
- **清晰分层**: 收集器和存储层次分明
- **低耦合**: 通过接口实现模块解耦
- **高内聚**: 相关功能集中在同一接口中

这些抽象接口设计为系统提供了良好的扩展性、可测试性和可维护性，同时保持了实现的简洁性。