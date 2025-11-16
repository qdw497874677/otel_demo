# Change: 添加 SpringBoot OpenTelemetry 三模块系统

## Why
创建完整的 OpenTelemetry 演示系统，展示分布式追踪在微服务架构中的实际应用，包括流式 LLM 服务追踪、数据收集和存储。

## What Changes
- 添加 LLM 流式服务模块：提供 HTTP 流式接口，集成 WebFlux 和 OTel 追踪
- 添加 OTel 收集器模块：接收、处理和分发追踪数据，采用抽象设计模式
- 添加 OTel 存储后端模块：内存存储实现，包含清晰的接口抽象层
- 模块间通过 OTel 协议进行数据通信

## Impact
- 新增三个核心服务模块
- 需要添加 SpringBoot、WebFlux、OTel 依赖
- 构建完整的端到端可观测性演示
- 为后续复杂场景奠定基础