# Maven 构建配置验证指南

## 问题检查清单

### 1. ✅ 已修复的问题

#### 语法错误修复
- **问题**: Java 中使用了 Kotlin 风格的 import 别名语法 (`as` 关键字)
- **位置**:
  - `otel-collector/src/main/java/com/otel/collector/config/CollectorConfig.java`
  - `otel-storage/src/main/java/com/otel/storage/config/StorageConfig.java`
- **修复**: 移除了 `as` 别名，使用完整的类名引用

#### 类名冲突修复
- **问题**: 配置类与接口类同名导致冲突
- **位置**: `StorageConfig.java`
- **修复**: 重命名配置类为 `StorageBackendConfig`

### 2. ✅ Maven 配置验证

#### 父项目配置 (pom.xml)
```xml
<project>
    <modelVersion>4.0.0</modelVersion>
    <groupId>com.otel.demo</groupId>
    <artifactId>otel-demo</artifactId>
    <version>1.0.0</version>
    <packaging>pom</packaging>

    <modules>
        <module>llm-service</module>
        <module>otel-collector</module>
        <module>otel-storage</module>
    </modules>

    <properties>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <spring-boot.version>3.2.0</spring-boot.version>
        <opentelemetry.version>1.32.0</opentelemetry.version>
    </properties>
</project>
```

#### 子模块配置
每个子模块都正确继承了父项目配置，包括：
- 正确的 parent 引用
- Spring Boot 依赖
- OpenTelemetry 依赖
- 测试依赖

### 3. ✅ 依赖管理

#### Spring Boot BOM
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-dependencies</artifactId>
    <version>${spring-boot.version}</version>
    <type>pom</type>
    <scope>import</scope>
</dependency>
```

#### OpenTelemetry BOM
```xml
<dependency>
    <groupId>io.opentelemetry</groupId>
    <artifactId>opentelemetry-bom</artifactId>
    <version>${opentelemetry.version}</version>
    <type>pom</type>
    <scope>import</scope>
</dependency>
```

## 构建步骤

### 1. 环境要求
- Java 17+
- Maven 3.6+
- 足够的内存 (建议 2GB+)

### 2. 验证构建
```bash
# 运行验证脚本
./scripts/verify-maven.sh

# 或手动验证
mvn validate
mvn compile -DskipTests
```

### 3. 完整构建
```bash
# 清理并编译
mvn clean compile

# 运行测试
mvn test

# 打包
mvn package -DskipTests

# 完整构建
mvn clean package
```

### 4. Docker 构建
```bash
# 构建 JAR 文件
mvn clean package -DskipTests

# 构建 Docker 镜像
docker-compose build

# 启动服务
docker-compose up -d
```

## 常见问题排查

### 1. 编译错误

#### 问题: 找不到符号
**症状**:
```
[ERROR] cannot find symbol
[ERROR]   symbol:   class CollectorConfig
```

**解决方案**:
- 检查 import 语句是否正确
- 确认类名拼写正确
- 验证依赖是否正确引入

#### 问题: 依赖冲突
**症状**:
```
[ERROR] Dependency convergence error
```

**解决方案**:
```xml
<dependencyManagement>
    <dependencies>
        <!-- 添加明确的依赖版本管理 -->
    </dependencies>
</dependencyManagement>
```

### 2. 运行时错误

#### 问题: Bean 创建失败
**症状**:
```
Parameter 0 of constructor in ... required a bean of type ... that could not be found.
```

**解决方案**:
- 检查 `@ComponentScan` 配置
- 确认配置类有 `@Configuration` 注解
- 验证 Bean 定义正确

#### 问题: 配置属性绑定失败
**症状**:
```
Could not resolve placeholder 'xxx' in value "${xxx}"
```

**解决方案**:
- 检查 `application.yml` 中的配置
- 确认 `@Value` 注解的使用
- 验证环境变量设置

### 3. 构建性能优化

#### 并行构建
```bash
mvn clean package -T 4  # 使用 4 个线程并行构建
```

#### 跳过不必要的步骤
```bash
mvn package -DskipTests -Dmaven.javadoc.skip=true
```

#### 增量构建
```bash
mvn compile  # 只编译，不打包
mvn war:war  # 只打包，不重新编译
```

## 质量检查

### 1. 代码格式化
```bash
mvn spotless:apply  # 如果配置了 Spotless 插件
```

### 2. 静态代码分析
```bash
mvn checkstyle:check
mvn pmd:check
mvn findbugs:check
```

### 3. 依赖安全检查
```bash
mvn dependency-check:check
```

## 部署准备

### 1. 生产环境构建
```bash
mvn clean package -Pprod
```

### 2. 创建可执行 JAR
```bash
# Spring Boot 插件会自动创建可执行 JAR
java -jar target/llm-service-1.0.0.jar
```

### 3. 创建 Docker 镜像
```bash
# 在各模块目录下
docker build -t otel-demo/llm-service .
docker build -t otel-demo/otel-collector .
docker build -t otel-demo/otel-storage .
```

## 调试技巧

### 1. 启用详细日志
```bash
mvn compile -X  # 启用调试日志
```

### 2. 查看依赖树
```bash
mvn dependency:tree
mvn dependency:analyze
```

### 3. 查看有效 POM
```bash
mvn help:effective-pom
```

## 最佳实践

### 1. 版本管理
- 使用语义化版本控制
- 在 `properties` 中统一管理版本号
- 定期更新依赖版本

### 2. 构建优化
- 使用并行构建提高速度
- 合理配置 Maven 内存
- 使用构建缓存

### 3. 安全考虑
- 定期检查依赖漏洞
- 不在代码中硬编码敏感信息
- 使用环境变量管理配置

---

按照这个指南，你的 Maven 项目应该能够正确构建和运行。如果遇到问题，请按照排查步骤逐一检查。