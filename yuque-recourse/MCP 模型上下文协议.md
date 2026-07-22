# MCP 模型上下文协议
> **原文链接**:
>
> + [MCP Overview](https://springdoc.cn/spring-ai/api/mcp/mcp-overview.html)
> + [MCP Client Boot Starter](https://springdoc.cn/spring-ai/api/mcp/mcp-client-boot-starter-docs.html)
> + [MCP Server Boot Starter](https://springdoc.cn/spring-ai/api/mcp/mcp-server-boot-starter-docs.html)
> + [MCP Helpers](https://springdoc.cn/spring-ai/api/mcp/mcp-helpers.html)
>

---

## 6.1 MCP 概述
### 什么是 MCP
**MCP（Model Context Protocol，模型上下文协议）** 是一个标准化协议，使 AI 模型能够以结构化方式与外部工具和资源交互。

MCP 充当了 AI 模型与现实世界之间的桥梁，允许它们通过一致的接口访问：

+ 数据库
+ API 服务
+ 文件系统
+ 其他外部服务

### MCP 与 Tool Calling 的关系
| 特性 | Tool Calling | MCP |
| --- | --- | --- |
| **范围** | Spring AI 内部机制 | 标准化开放协议 |
| **调用方式** | 调用本地 Java 方法 | 调用远程 MCP 服务器 |
| **生态** | 仅限 Spring AI 应用 | 跨语言、跨平台 |
| **部署** | 应用内嵌 | 独立服务 |


**关系**：MCP 是更高级的抽象，Tool Calling 是 Spring AI 的内部实现。MCP 服务器可以暴露工具给多个客户端使用。

---

## 6.2 MCP 架构
### 三层架构
```plain
┌─────────────────────────────────────────┐
│  Client/Server Layer (顶层)            │
│  - McpClient: 管理客户端操作            │
│  - McpServer: 处理服务端协议操作          │
├─────────────────────────────────────────┤
│  Session Layer (中间层)                  │
│  - McpSession: 核心会话管理               │
│  - 维护连接状态和通信模式                 │
├─────────────────────────────────────────┤
│  Transport Layer (底层)                  │
│  - McpTransport: 消息传输和序列化         │
│  - 支持 STDIO、HTTP/SSE、Streamable-HTTP │
└─────────────────────────────────────────┘
```

### 核心组件
#### MCP Client
负责建立和管理与 MCP 服务器的连接：

+ 协议版本协商
+ 能力协商
+ 消息传输和 JSON-RPC 通信
+ 工具发现和执行
+ 资源访问和管理
+ Prompt 系统交互

#### MCP Server
提供工具、资源和能力给客户端：

+ 服务端协议操作实现
+ 工具暴露和发现
+ 资源管理（基于 URI）
+ Prompt 模板提供
+ 结构化日志和通知
+ 并发客户端连接管理

---

## 6.3 MCP Client Boot Starter
### Starter 依赖
**标准 Client Starter**（支持 STDIO、Servlet-based Streamable-HTTP、SSE）：

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-mcp-client</artifactId>
</dependency>

```

**WebFlux Client Starter**（响应式 Streamable-HTTP、SSE）：

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-mcp-client-webflux</artifactId>
</dependency>

```

### 配置属性
#### 通用属性（`spring.ai.mcp.client`）
| 属性 | 说明 | 默认值 |
| --- | --- | --- |
| `enabled` | 启用/禁用 MCP Client | `true` |
| `name` | Client 实例名称 | `spring-ai-mcp-client` |
| `version` | Client 版本 | `1.0.0` |
| `type` | Client 类型（SYNC/ASYNC） | `SYNC` |
| `request-timeout` | 请求超时时间 | `20s` |
| `toolcallback.enabled` | 启用 Tool Callback 集成 | `true` |


#### STDIO Transport 配置
```yaml
spring:
  ai:
    mcp:
      client:
        stdio:
          servers-configuration: classpath:mcp-servers.json
          connections:
            server1:
              command: /path/to/server
              args:
                - --port=8080
              env:
                API_KEY: your-api-key
```

#### SSE Transport 配置
```yaml
spring:
  ai:
    mcp:
      client:
        sse:
          connections:
            server1:
              url: http://localhost:8080
            server2:
              url: http://otherserver:8081
              sse-endpoint: /custom-sse
```

#### Streamable-HTTP Transport 配置
```yaml
spring:
  ai:
    mcp:
      client:
        streamable-http:
          connections:
            server1:
              url: http://localhost:8080
              endpoint: /mcp
```

### Windows STDIO 特殊配置
Windows 批处理文件需要 `cmd.exe /c` 包装：

```json
{
  "mcpServers": {
    "filesystem": {
      "command": "cmd.exe",
      "args": [
        "/c",
        "npx",
        "-y",
        "@modelcontextprotocol/server-filesystem",
        "C:\\Users\\username\\Desktop"
      ]
    }
  }
}
```

### Client 自定义
```java
@Component
public class CustomMcpSyncClientCustomizer implements McpClientCustomizer<McpClient.SyncSpec> {
    @Override
    public void customize(String serverConfigurationName, McpClient.SyncSpec spec) {
        spec.requestTimeout(Duration.ofSeconds(30));
        
        // 设置采样处理器
        spec.sampling((CreateMessageRequest messageRequest) -> {
            // 处理采样请求
            return result;
        });
        
        // 设置工具变更通知
        spec.toolsChangeConsumer((List<McpSchema.Tool> tools) -> {
            // 处理工具列表变更
        });
    }
}
```

---

## 6.4 MCP Server Boot Starter
### Starter 依赖
| Server 类型 | 依赖 | 配置属性 |
| --- | --- | --- |
| **STDIO** | `spring-ai-starter-mcp-server` | `spring.ai.mcp.server.stdio=true` |
| **SSE WebMVC** | `spring-ai-starter-mcp-server-webmvc` | `spring.ai.mcp.server.protocol=SSE` |
| **Streamable-HTTP WebMVC** | `spring-ai-starter-mcp-server-webmvc` | `spring.ai.mcp.server.protocol=STREAMABLE` |
| **Stateless WebMVC** | `spring-ai-starter-mcp-server-webmvc` | `spring.ai.mcp.server.protocol=STATELESS` |
| **SSE WebFlux** | `spring-ai-starter-mcp-server-webflux` | `spring.ai.mcp.server.protocol=SSE` |
| **Streamable-HTTP WebFlux** | `spring-ai-starter-mcp-server-webflux` | `spring.ai.mcp.server.protocol=STREAMABLE` |


### Server 能力
| 能力 | 说明 |
| --- | --- |
| **Tools** | 暴露可被语言模型调用的工具 |
| **Resources** | 标准化方式暴露资源给客户端 |
| **Prompts** | 标准化方式暴露 Prompt 模板 |
| **Completions** | 为 Prompt 和资源 URI 提供自动完成建议 |
| **Logging** | 结构化日志消息发送给客户端 |
| **Progress** | 长时操作的进度跟踪 |


### Server 配置示例
```yaml
spring:
  ai:
    mcp:
      server:
        name: my-mcp-server
        version: 1.0.0
        type: SYNC  # 或 ASYNC
        protocol: STREAMABLE  # 或 SSE, STATELESS
        stdio: false
        annotation-scanner:
          enabled: true
```

---

## 6.5 MCP Annotations
### Server 注解
| 注解 | 说明 |
| --- | --- |
| `@McpTool` | 标记方法为 MCP 工具，自动生成 JSON Schema |
| `@McpResource` | 通过 URI 模板提供资源访问 |
| `@McpPrompt` | 生成 Prompt 消息 |
| `@McpComplete` | 提供自动完成功能 |


### Client 注解
| 注解 | 说明 |
| --- | --- |
| `@McpLogging` | 处理日志消息通知 |
| `@McpSampling` | 处理采样请求 |
| `@McpElicitation` | 处理信息收集请求 |
| `@McpProgress` | 处理进度通知 |


### 特殊参数
| 参数类型 | 说明 |
| --- | --- |
| `McpSyncRequestContext` | 同步操作上下文（统一接口） |
| `McpAsyncRequestContext` | 异步操作上下文（Mono-based） |
| `McpTransportContext` | 无状态操作的传输上下文 |
| `@McpProgressToken` | 接收进度 Token |
| `McpMeta` | 访问 MCP 请求元数据 |


### 工具定义示例
```java
@Component
public class CalculatorTools {

    @McpTool(name = "add", description = "Add two numbers together")
    public int add(
            @McpToolParam(description = "First number", required = true) int a,
            @McpToolParam(description = "Second number", required = true) int b) {
        return a + b;
    }

    @McpTool(name = "multiply", description = "Multiply two numbers")
    public double multiply(
            @McpToolParam(description = "First number", required = true) double x,
            @McpToolParam(description = "Second number", required = true) double y) {
        return x * y;
    }
}
```

### 资源定义示例
```java
@Component
public class ConfigResources {

    @McpResource(uri = "config://{key}", name = "Configuration")
    public String getConfig(@McpArg(description = "Configuration key") String key) {
        return configData.get(key);
    }
}
```

---

## 6.6 完整示例
### MCP Server 示例
```java
@SpringBootApplication
public class WeatherMcpServer {
    
    public static void main(String[] args) {
        SpringApplication.run(WeatherMcpServer.class, args);
    }
    
    @Bean
    public ToolCallbackProvider weatherTools(WeatherService weatherService) {
        return MethodToolCallbackProvider.builder()
            .toolObjects(weatherService)
            .build();
    }
}

@Service
public class WeatherService {
    
    @Tool(description = "Get weather information by city name")
    public String getWeather(@ToolParam(description = "City name") String cityName) {
        return "Weather in " + cityName + ": Sunny, 25°C";
    }
}
```

### MCP Client 示例
```java
@Service
public class WeatherAssistant {
    
    private final ChatClient chatClient;
    
    public WeatherAssistant(ChatClient.Builder builder, 
                           List<McpSyncClient> mcpClients) {
        this.chatClient = builder
            .defaultToolCallbacks(new SyncMcpToolCallbackProvider(mcpClients))
            .build();
    }
    
    public String askAboutWeather(String question) {
        return chatClient.prompt()
            .user(question)
            .call()
            .content();
    }
}
```

---

## 6.7 传输协议对比
| 协议 | 适用场景 | 特点 |
| --- | --- | --- |
| **STDIO** | 本地进程通信 | 服务器运行在宿主应用内，通过标准输入输出通信 |
| **SSE** | 实时推送 | 服务器独立进程，支持多客户端连接，Server-Sent Events |
| **Streamable-HTTP** | 现代 Web 应用 | 使用 HTTP POST/GET，可选 SSE 流，替代 SSE 传输 |
| **Stateless** | 微服务/云原生 | 无会话状态，适合无服务器部署 |


---

## 6.8 工具过滤和命名
### 工具过滤
```java
@Component
public class CustomMcpToolFilter implements McpToolFilter {
    
    @Override
    public boolean test(McpConnectionInfo connectionInfo, McpSchema.Tool tool) {
        // 排除特定客户端的工具
        if (connectionInfo.clientInfo().name().equals("restricted-client")) {
            return false;
        }
        // 只包含特定前缀的工具
        if (tool.name().startsWith("allowed_")) {
            return true;
        }
        return true;
    }
}
```

### 工具名称前缀
默认使用 `DefaultMcpToolNamePrefixGenerator`：

+ 非字母数字字符替换为下划线
+ 重复工具名添加计数前缀（`alt_1_toolName`）
+ 确保名称唯一性，最大 64 字符

---

## 6.9 Spring AI 2.0 升级注意
### 依赖变更
| 旧依赖（MCP SDK < 1.0） | 新依赖（Spring AI >= 2.0） |
| --- | --- |
| `io.modelcontextprotocol.sdk:mcp-spring-webflux` | `org.springframework.ai:mcp-spring-webflux` |
| `io.modelcontextprotocol.sdk:mcp-spring-webmvc` | `org.springframework.ai:mcp-spring-webmvc` |


### 包路径变更
| 类 | 旧包路径 | 新包路径 |
| --- | --- | --- |
| `WebFluxSseServerTransportProvider` | `io.modelcontextprotocol.server.transport` | `org.springframework.ai.mcp.server.webflux.transport` |
| `WebMvcSseServerTransportProvider` | `io.modelcontextprotocol.server.transport` | `org.springframework.ai.mcp.server.webmvc.transport` |


---

## 6.10 最佳实践
1. **选择合适的传输协议**：本地集成用 STDIO，远程服务用 Streamable-HTTP
2. **合理设计工具粒度**：工具功能要单一、清晰
3. **清晰的描述**：工具描述要准确，让 AI 知道何时使用
4. **错误处理**：工具执行失败返回友好错误信息
5. **权限控制**：敏感操作需要额外验证
6. **版本管理**：MCP Server 要定义明确的版本
7. **文档完善**：为工具和资源提供详细文档

---

## 6.11 与 Tool Calling 的选择指南
| 场景 | 推荐方案 |
| --- | --- |
| 单应用内部工具 | Tool Calling |
| 多应用共享工具 | MCP Server |
| 跨语言工具调用 | MCP |
| 需要动态发现工具 | MCP |
| 简单的本地功能 | Tool Calling |
| 复杂的业务系统 | MCP Server + Tool Calling |


