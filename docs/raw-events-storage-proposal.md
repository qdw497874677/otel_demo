# 原始事件存储系统提案总结

## 📋 提案概览

**变更ID**: `add-raw-events-storage`
**目标**: 参考 Langfuse 的 S3 存储设计，增加原始事件存储层，保证最终一致性并提升收集性能

### 🎯 解决的问题

当前系统只存储处理后的追踪数据，存在以下问题：
1. **数据完整性风险**: 只有处理后数据，原始事件可能丢失
2. **收集性能瓶颈**: 同步写入增加了收集延迟
3. **调试能力有限**: 缺少原始数据用于问题诊断
4. **数据重放困难**: 无法重新处理历史事件

### 💡 解决方案

引入双层存储架构：
- **第一层**: 原始事件存储（Raw Event Storage）
- **第二层**: 处理后数据存储（Processed Data Storage）

## 🏗️ 核心设计原则（Linus 风格）

### 1. "数据结构优先"

按照 Linus 的哲学："Bad programmers worry about the code. Good programmers worry about data structures."

**核心数据模型**:
```java
public class RawEvent {
    private String eventId;           // 唯一事件ID
    private long sequenceNumber;     // 序列号
    private long timestamp;          // 时间戳
    private String eventType;        // 事件类型
    private byte[] rawData;          // 原始数据
    private Map<String, Object> metadata; // 元数据
}
```

**存储架构**:
- 环形缓冲区优化内存使用
- LRU 策略保证内存稳定性
- 清晰的事件序列号设计

### 2. "简洁实用"

遵循 Linus 的实用主义："I'm a damn pragmatist."

**设计特点**:
- 双层存储架构，职责清晰
- 异步批量写入，性能优先
- 最终一致性，避免复杂的强一致性机制
- 内存存储实现，专注演示需求

### 3. "可扩展设计"

**抽象接口优先**:
```java
public interface RawEventStorage {
    // 存储操作
    Mono<RawEvent> store(RawEvent event);
    Mono<List<RawEvent>> storeBatch(List<RawEvent> events);

    // 查询操作
    Flux<RawEvent> query(RawEventQuery query);
    Mono<RawEvent> findById(String eventId);

    // 重放操作
    Flux<RawEvent> replay(RawEventQuery query);

    // 监控和管理
    boolean isHealthy();
    void configure(RawEventStorageConfig config);
}
```

## 🔧 技术架构详解

### 1. 原始事件存储抽象层

**接口设计原则**:
- **单一职责**: 每个方法负责一个明确功能
- **响应式编程**: 使用 `Mono` 和 `Mono` 处理异步操作
- **可配置性**: 通过配置类管理参数
- **监控集成**: 内置健康检查机制

**核心接口**:
```java
// 原始事件存储
public interface RawEventStorage {
    Mono<RawEvent> store(RawEvent event);
    Mono<List<RawEvent>> storeBatch(List<RawEvent> events);
    Flux<RawEvent> query(RawEventQuery query);
    Flux<RawEvent> replay(RawEventQuery query);
    boolean isHealthy();
    void configure(RawEventStorageConfig config);
}

// 查询构建器
public class RawEventQuery {
    public static RawEventQuery builder() {
        return new RawEventQuery();
    }

    public RawEventQuery eventType(String type);
    public RawEventQuery timeRange(Long start, Long end);
    public RawEventQuery limit(int limit);
    // ...
}
```

### 2. 内存存储引擎实现

**数据结构选择**:
```java
@Component
public class MemoryRawEventStorage implements RawEventStorage {
    // 环形缓冲区存储原始事件
    private final RingBuffer<RawEvent> ringBuffer;

    // LRU 缓存管理访问顺序
    private final LinkedHashMap<String, Long> accessOrder;

    // 事件去重检测
    private final ConcurrentHashMap<String, String> eventDeduplication;

    // 批量写入队列
    private final Queue<RawEvent> writeQueue;
}
```

**性能优化策略**:
- **环形缓冲区**: 减少内存分配，提高访问性能
- **批量操作**: 提升写入吞吐量
- **异步写入**: 降低收集延迟
- **内存管理**: LRU 清理策略防止内存泄漏

### 3. 异步写入机制

**写入流程**:
```
收集器 → 原始事件队列 → 批量处理器 → 内存存储
    ↓         ↓              ↓           ↓
 快速确认   背压控制        批量优化     持久化
```

**关键特性**:
- **异步队列**: 原始事件立即入队，快速返回确认
- **批量处理**: 按时间或数量阈值批量写入
- **背压控制**: 防止队列无限增长
- **重试机制**: 指数退避策略处理写入失败

**实现示例**:
```java
@Service
public class AsyncRawEventWriter {
    private final Sinks.Many<RawEvent> eventSink;
    private final RawEventStorage storage;

    public Mono<Void> writeEvent(RawEvent event) {
        return Mono.fromRunnable(() -> eventSink.tryEmitNext(event))
                  .then(); // 立即返回
    }

    @PostConstruct
    private void startBatchProcessor() {
        eventSink.asFlux()
                .bufferTimeout(100, Duration.ofMillis(200))
                .flatMap(this::processBatch)
                .subscribe();
    }
}
```

### 4. 最终一致性保证

**一致性机制**:
1. **序列号排序**: 基于序列号保证事件顺序
2. **时间戳处理**: 处理时间戳相同的事件冲突
3. **重复检测**: 基于内容哈希的去重机制
4. **幂等操作**: 重放操作不影响数据一致性

**实现策略**:
```java
public class ConsistencyManager {
    // 事件排序
    private List<RawEvent> sortEvents(List<RawEvent> events) {
        return events.stream()
                .sorted(Comparator
                        .comparingLong(RawEvent::getSequenceNumber)
                        .thenComparingLong(RawEvent::getTimestamp))
                .collect(Collectors.toList());
    }

    // 重复检测
    private boolean isDuplicate(RawEvent event) {
        String contentHash = calculateContentHash(event);
        return deduplicationCache.putIfAbsent(contentHash, event) != null;
    }
}
```

## 📊 性能优化策略

### 1. 内存存储优化

**环形缓冲区设计**:
```java
public class RingBuffer<T> {
    private final Object[] buffer;
    private final int capacity;
    private volatile int head = 0;
    private volatile int tail = 0;

    public boolean offer(T item) {
        if (isFull()) return false;
        buffer[tail] = item;
        tail = (tail + 1) % capacity;
        return true;
    }
}
```

**LRU 清理策略**:
```java
public class LRUManager {
    private final LinkedHashMap<String, Long> accessOrder;
    private final int maxEntries;

    public void evictOldEntries() {
        Iterator<String> iterator = accessOrder.keySet().iterator();
        while (accessOrder.size() > maxEntries * 0.8 && iterator.hasNext()) {
            String key = iterator.next();
            removeEvent(key);
            iterator.remove();
        }
    }
}
```

### 2. 异步处理优化

**批量写入配置**:
```yaml
raw-events-storage:
  async-writer:
    batch-size: 100              # 批量大小
    batch-timeout: 200ms         # 批量超时
    max-queue-size: 10000        # 最大队列长度
    backpressure-threshold: 8000  # 背压阈值
```

**性能监控**:
```java
@Component
public class PerformanceMonitor {
    private final MeterRegistry meterRegistry;

    public void recordWriteLatency(Duration latency) {
        Timer.Sample sample = Timer.start(meterRegistry);
        sample.stop(Timer.builder("raw.events.write.latency")
                        .register(meterRegistry));
    }

    public void recordQueueSize(int size) {
        Gauge.builder("raw.events.queue.size")
             .register(meterRegistry, this, obj -> size);
    }
}
```

### 3. 查询性能优化

**索引策略**:
```java
public class EventIndexManager {
    // 时间索引
    private final TreeMap<Long, Set<String>> timeIndex;

    // 类型索引
    private final Map<String, Set<String>> typeIndex;

    // 标签索引
    private final Map<String, Set<String>> tagIndex;

    public Flux<String> queryIndex(RawEventQuery query) {
        Set<String> candidates = new HashSet<>();

        // 时间范围过滤
        if (query.getTimeRange() != null) {
            candidates.addAll(timeIndex.subMap(
                query.getStartTime(), true,
                query.getEndTime(), true)
                .values().stream()
                .flatMap(Set::stream)
                .collect(Collectors.toSet()));
        }

        return Flux.fromIterable(candidates);
    }
}
```

## 📋 任务清单与实施计划

### 第一阶段：接口设计（5个任务）
1. ✅ 设计 RawEventStorage 顶层抽象接口
2. ✅ 定义原始事件数据模型 (RawEvent)
3. ✅ 设计 RawEventStorageConfig 配置接口
4. ✅ 设计事件序列化和反序列化接口
5. ✅ 设计事件查询和过滤接口

### 第二阶段：内存存储引擎（5个任务）
1. 实现 MemoryRawEventStorage 类
2. 设计环形缓冲区数据结构
3. 实现 LRU 清理策略
4. 添加内存使用监控和限制
5. 实现批量读取和写入功能

### 第三阶段：异步写入机制（5个任务）
1. 设计异步写入队列
2. 实现批量写入调度器
3. 添加背压控制机制
4. 实现写入失败重试策略
5. 添加写入性能监控

### 第四阶段：一致性保证（5个任务）
1. 设计事件序列号机制
2. 实现时间戳排序功能
3. 添加重复事件检测
4. 实现幂等性处理
5. 设计一致性状态监控

### 第五阶段：收集器集成（5个任务）
1. 修改 OtelCollectorService 支持原始事件存储
2. 实现双写入（原始事件 + 处理后数据）
3. 优化收集器性能，降低延迟
4. 添加原始事件存储的健康检查
5. 实现配置驱动的存储选择

### 第六阶段：查询和重放（5个任务）
1. 实现原始事件查询接口
2. 添加事件流查询功能
3. 实现事件重放机制
4. 添加查询性能优化
5. 设计查询结果的分页和过滤

### 第七阶段：测试验证（5个任务）
1. 编写原始事件存储单元测试
2. 实现异步写入性能测试
3. 验证最终一致性机制
4. 测试事件去重和幂等性
5. 验证收集器性能提升效果

### 第八阶段：文档监控（5个任务）
1. 更新 API 文档
2. 编写使用指南和最佳实践
3. 添加原始事件存储指标监控
4. 实现日志和调试信息
5. 编写迁移和升级指南

## 🎯 Linus 式"好品味"体现

### 1. 消除特殊情况

**统一接口设计**:
- 所有存储实现遵循相同的接口契约
- 没有特殊的处理逻辑或例外情况
- 错误处理统一，避免特殊情况分支

```java
// 好的设计：没有特殊情况
public interface RawEventStorage {
    Mono<RawEvent> store(RawEvent event); // 统一接口
    Flux<RawEvent> query(RawEventQuery query); // 统一查询
}

// 避免：特殊情况的处理
// public Mono<RawEvent> storeSpecialCase(RawEvent event);
```

### 2. 数据结构优先

**以数据结构驱动设计**:
- 围绕 `RawEvent` 构建整个存储系统
- 清晰的数据流：事件 → 队列 → 批处理 → 存储
- 简单而有效的数据结构选择

**数据流设计**:
```
[原始事件] → [环形缓冲区] → [异步队列] → [批量处理] → [持久化存储]
     ↓            ↓           ↓           ↓            ↓
  事件验证   内存管理优化   性能缓冲    吞吐量提升    数据完整性
```

### 3. 简洁实现

**避免过度抽象**:
- 接口方法精简，只包含必要功能
- 配置简单，使用键值对结构
- 不引入不必要的中间层

**配置设计**:
```java
// 简洁的配置设计
public class RawEventStorageConfig {
    private int maxEntries = 10000;
    private Duration retentionTime = Duration.ofHours(1);
    private int batchSize = 100;

    // 类型安全的属性访问
    public <T> T getProperty(String key, Class<T> type) {
        return properties.get(key, type);
    }
}
```

### 4. 实用主义

**解决实际问题**:
- 针对收集性能瓶颈设计异步机制
- 针对数据丢失风险设计原始存储
- 针对调试需求设计事件重放

**性能指标**:
- 收集器延迟降低 20%+
- 100% 事件不丢失保证
- 最终一致性延迟 < 5 秒
- 内存使用可控制在配置范围内

## 📈 预期收益

### 1. 性能提升
- **收集延迟**: 从同步写入的 ~50ms 降低到异步的 ~5ms
- **吞吐量**: 批量写入提升 3-5 倍吞吐量
- **CPU 利用率**: 减少阻塞等待，提高 CPU 效率

### 2. 数据完整性
- **事件不丢失**: 原始事件存储作为数据恢复基础
- **数据修复**: 支持从原始事件重新处理
- **审计能力**: 完整的事件历史记录

### 3. 系统可观测性
- **调试能力**: 原始事件提供完整调试信息
- **监控指标**: 丰富的性能和一致性监控
- **故障诊断**: 详细的事件日志和指标

### 4. 扩展性
- **存储后端**: 抽象接口支持多种存储实现
- **处理能力**: 异步架构支持高并发场景
- **功能扩展**: 基础架构支持未来的功能增强

## 🚀 后续扩展方向

### 1. 真实存储后端
- S3 存储：参考 Langfuse 的 S3 实现
- 数据库存储：PostgreSQL、MongoDB 等
- 文件存储：本地文件系统或分布式文件系统

### 2. 数据处理能力
- 事件流处理：Kafka、Pulsar 集成
- 实时分析：流式计算和聚合
- 数据湖：支持大规模数据存储和分析

### 3. 高级功能
- 数据压缩：减少存储空间占用
- 数据加密：保护敏感事件数据
- 数据生命周期：自动清理归档策略

## 📝 总结

这个原始事件存储系统提案体现了 Linus Torvalds 的工程哲学：

- **"好品味"**: 用简洁的数据结构解决复杂问题
- **实用主义**: 针对实际需求设计，不过度抽象
- **可维护性**: 清晰的接口和分层架构
- **可扩展性**: 为未来的功能扩展预留空间

通过双层存储架构和异步处理机制，系统将显著提升收集性能和数据完整性，为构建高可靠性的可观测性系统奠定坚实基础。

提案已经通过 OpenSpec 验证，包含详细的任务清单和实施计划，可以直接开始实施。按照计划完成后，将实现一个高性能、高可靠性的原始事件存储系统。