# OpenTelemetry Demo System

完整的 OpenTelemetry 演示系统，展示分布式追踪在微服务架构中的实际应用。

## 系统架构

系统包含三个核心模块：

1. **LLM 流式服务** (端口 8080)
   - 提供流式 LLM 接口
   - 集成 OpenTelemetry 追踪
   - 支持背压控制和错误处理

2. **OTel 收集器** (端口 8081, 4317, 4318)
   - 接收 OTLP 格式追踪数据
   - 数据处理和转换
   - 分发到存储后端

3. **OTel 存储后端** (端口 8082)
   - 内存存储实现
   - LRU 清理策略
   - 查询和索引功能

## 快速启动

### 使用 Docker Compose

```bash
# 构建项目
mvn clean package -DskipTests

# 启动所有服务
docker-compose up -d

# 查看日志
docker-compose logs -f

# 停止服务
docker-compose down
```

### 本地开发

```bash
# 启动 LLM 服务
cd llm-service && mvn spring-boot:run

# 启动收集器
cd otel-collector && mvn spring-boot:run

# 启动存储后端
cd otel-storage && mvn spring-boot:run
```

## API 接口

### LLM 服务

- **流式接口**: `POST http://localhost:8080/api/llm/stream`
  ```json
  {
    "model": "gpt-3.5-turbo",
    "prompt": "Hello, how are you?",
    "max_tokens": 100,
    "temperature": 0.7
  }
  ```

- **健康检查**: `GET http://localhost:8080/api/llm/health`

### OTel 收集器

- **接收追踪数据 (JSON)**: `POST http://localhost:8081/api/traces`
- **接收追踪数据 (ProtoBuf)**: `POST http://localhost:8081/api/v1/traces`
- **健康检查**: `GET http://localhost:8081/api/health`
- **指标查询**: `GET http://localhost:8081/api/metrics`

### OTel 存储后端

- **存储追踪数据**: `POST http://localhost:8082/api/traces`
- **查询追踪数据**: `GET http://localhost:8082/api/traces`
- **按 ID 查询**: `GET http://localhost:8082/api/traces/{traceId}`
- **时间范围查询**: `GET http://localhost:8082/api/traces/time-range?start={time}&end={time}`
- **健康检查**: `GET http://localhost:8082/api/health`
- **存储指标**: `GET http://localhost:8082/api/metrics`

## 配置说明

### 环境变量

#### LLM 服务
- `OTEL_EXPORTER_OTLP_ENDPOINT`: OTel 导出器端点
- `OTEL_SERVICE_NAME`: 服务名称
- `OTEL_RESOURCE_ATTRIBUTES`: 资源属性

#### OTel 收集器
- `COLLECTOR_CONFIG_RECEIVERS_OTLP_ENDPOINT`: OTLP 接收器端点
- `COLLECTOR_CONFIG_EXPORTERS_STORAGE_ENDPOINT`: 存储导出器端点

#### OTel 存储后端
- `STORAGE_CONFIG_MAX_ENTRIES`: 最大存储条目数
- `STORAGE_CONFIG_RETENTION_TIME`: 数据保留时间

### 应用配置

每个模块都有对应的 `application.yml` 配置文件，包含：
- 服务端口配置
- OpenTelemetry 设置
- 日志级别配置
- 管理端点配置

## 监控和观测

### 健康检查端点

每个服务都提供健康检查端点：
- LLM 服务: `/api/llm/health`
- 收集器: `/api/health`
- 存储后端: `/api/health`

### 指标端点

Spring Boot Actuator 提供的指标端点：
- `/actuator/metrics`
- `/actuator/prometheus`
- `/actuator/health`

### 分布式追踪

系统自动生成和传播分布式追踪上下文：
- Trace ID 在整个调用链中保持一致
- Span 记录每个操作的详细信息
- 自动收集性能指标和错误信息

## 开发指南

### 项目结构

```
otel-demo/
├── llm-service/          # LLM 流式服务
├── otel-collector/       # OTel 收集器
├── otel-storage/         # OTel 存储后端
├── docker-compose.yml    # Docker 编排文件
├── README.md            # 项目文档
└── pom.xml              # Maven 父项目配置
```

### 扩展开发

1. **添加新的处理器**: 实现 `DataProcessor` 接口
2. **添加新的导出器**: 实现 `DataExporter` 接口
3. **添加新的存储后端**: 实现 `TraceStorage` 接口

### 测试

```bash
# 运行单元测试
mvn test

# 运行集成测试
mvn verify

# 测试流式接口
curl -X POST http://localhost:8080/api/llm/stream \
  -H "Content-Type: application/json" \
  -d '{"model":"gpt-3.5-turbo","prompt":"Hello","max_tokens":10}'
```

## 故障排除

### 常见问题

1. **服务无法启动**: 检查端口是否被占用
2. **追踪数据丢失**: 检查 OTel 配置和网络连接
3. **存储空间不足**: 调整存储配置和清理策略

### 日志查看

```bash
# 查看所有服务日志
docker-compose logs

# 查看特定服务日志
docker-compose logs llm-service
docker-compose logs otel-collector
docker-compose logs otel-storage
```

## 性能优化

1. **批处理大小**: 调整收集器的批处理配置
2. **内存限制**: 配置存储后端的内存使用
3. **并发控制**: 优化流式处理的并发度

## 许可证

MIT License