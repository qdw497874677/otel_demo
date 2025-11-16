# Project Context

## Purpose
OpenTelemetry 演示项目，展示可观测性最佳实践、分布式追踪和监控技术的实际应用。

## Tech Stack
- OpenTelemetry (OTel) - 核心可观测性框架
- Go/Python/TypeScript - 多语言演示实现
- Docker - 容器化部署
- Prometheus - 指标收集和存储
- Jaeger/Tempo - 分布式追踪
- Grafana - 可视化和仪表盘

## Project Conventions

### Code Style
- Linus 式的实用主义代码风格：简单、直接、无废话
- 函数必须简洁（< 50 行），单职责原则
- 命名必须直观，拒绝过度抽象
- 注释解释"为什么"，不是"是什么"

### Architecture Patterns
- 微服务架构，每个服务单一职责
- 基于事件驱动的异步通信
- 优雅降级，容错优先
- 零依赖注入，直截了当的依赖管理

### Testing Strategy
- 单元测试覆盖核心业务逻辑
- 集成测试验证服务间交互
- 混沌工程测试系统韧性
- 性能测试确保可扩展性

### Git Workflow
- 主分支：main
- 功能分支：feature/description
- 提交信息：简洁明了，避免废话
- 代码审查：关注架构和性能

## Domain Context
本项目专注于可观测性技术栈的演示，包括：
- 分布式追踪的端到端实现
- 指标收集的最佳实践
- 日志聚合和关联分析
- SLA/SLO 监控和告警

## Important Constraints
- 性能：监控开销必须 < 5%
- 可靠性：监控系统不能影响业务稳定性
- 安全：敏感数据必须脱敏
- 成本：存储和传输成本可控

## External Dependencies
- OpenTelemetry Collector
- Prometheus 服务器
- Jaeger/Tempo 追踪后端
- Grafana 仪表盘
- 云服务商的监控集成
