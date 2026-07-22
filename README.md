# Spring AI 学习示例项目

本项目是一个完整的 **Spring AI** 学习演示项目，涵盖了 Spring AI 的核心功能模块，包括对话功能、提示词工程、会话记忆管理、结构化输出、工具调用以及 MCP (Model Context Protocol) 协议等。通过实际代码示例，帮助理解和掌握 Spring AI 的各种能力。

---

## 项目概述

### 项目包含的核心功能

| 功能模块 | 说明 | 对应笔记 |
|---------|------|---------|
| **对话功能** | ChatClient 基础对话、流式输出 | `ChatClient.md` |
| **提示词工程** | Prompt Template、角色设定、Few-Shot、Chain-of-Thought | `Prompt.md` |
| **会话记忆** | 多轮对话记忆管理、历史记录 | `记忆.md` |
| **结构化输出** | 将 AI 输出映射为 Java 对象 | `结构化输出.md` |
| **工具调用** | @Tool 注解定义本地工具 | `工具调用 Tool.md` |
| **MCP 协议** | 标准化工具/资源暴露协议 | `MCP 模型上下文协议.md` |


### 项目架构

```
demo-springAi-parent/          # 父项目（POM）
├── mcp-server/                # Spring AI 核心功能模块（端口 8888）
│   ├── 普通对话功能（ChatClient）
│   ├── 提示词工程（Prompt Engineering）
│   ├── 会话记忆管理（Chat Memory）
│   ├── 结构化输出转换（Structured Output）
│   ├── 本地 Tool Calling（工具调用）
│   └── MCP Server（MCP 协议支持）
│       ├── MCP Tools（13个工具）
│       └── MCP Resources（2个资源）
│
└── mcp-client-service/        # MCP Client 模块（端口 8081）
    ├── 连接到 MCP Server
    ├── 调用 MCP Server 的工具
    └── 对外提供 REST API
```

---

## 学习笔记

项目中的 `yuque-recourse` 目录包含了详细的 Controller 学习笔记，按功能模块分类：

| 笔记文件 | 内容说明 |
|---------|---------|
| `ChatClient.md` | ChatClient 核心 API 使用说明 |
| `MCP 模型上下文协议.md` | MCP 协议原理与实现详解 |
| `Prompt.md` | 提示词工程（Prompt Engineering）技巧 |
| `SpringAiDemo-实战.md` | 完整实战案例与代码解析 |
| `工具调用 Tool.md` | Tool Calling 机制与工具定义 |
| `结构化输出.md` | 结构化输出转换（Structured Output） |
| `记忆.md` | 会话记忆管理（Chat Memory）实现 |

---

## 环境要求

| 依赖 | 版本 | 说明 |
|------|------|------|
| Java | 17+ | 编程语言 |
| Maven | 3.6+ | 构建工具 |
| Spring Boot | 4.1.0 | 基础框架 |
| Spring AI | 2.0.0 | AI 能力核心 |

### 大模型配置

本项目使用 **阿里云百炼平台** 的 qwen3.7-plus 模型，需要在 `application.yaml` 中配置：

```yaml
spring:
  ai:
    openai:
      api-key: your-api-key-here
      base-url: https://your-endpoint.cn-beijing.maas.aliyuncs.com/compatible-mode/v1
      chat:
        model: qwen3.7-plus
```

> 注意：请替换为自己的 API Key 和 Base URL

---

## 模块详细说明

### 1. MCP Server 模块（端口 8888）

MCP Server 是核心服务，提供多种 AI 能力：

#### 1.1 MCP Tools（工具）- 13个

通过 `@Tool` 注解定义，供 AI 自动调用：

| 类别 | 工具名 | 功能描述 |
|------|--------|----------|
| **计算器** | `calculator_add` | 两个数字相加 |
| **计算器** | `calculator_multiply` | 两个数字相乘 |
| **计算器** | `calculator_divide` | 两个数字相除 |
| **天气** | `get_weather` | 获取指定城市天气信息 |
| **天气** | `get_weather_advice` | 根据天气获取出行建议 |
| **产品** | `get_product_by_id` | 根据产品ID查询详细信息 |
| **产品** | `search_products_by_category` | 按类别搜索产品 |
| **产品** | `get_all_products` | 获取所有产品列表 |
| **产品** | `check_stock` | 检查产品库存是否充足 |
| **时间** | `get_current_time` | 获取当前日期和时间 |
| **时间** | `get_current_date` | 获取当前日期 |
| **时间** | `get_day_of_week` | 获取今天是星期几 |
| **时间** | `days_until` | 计算距离指定日期还有多少天 |

#### 1.2 MCP Resources（资源）- 2个

通过 `@McpResource` 注解定义：

| URI 模板 | 名称 | 描述 |
|----------|------|------|
| `config://{key}` | 应用配置 | 获取应用配置信息 |
| `product://{id}` | 产品资源 | 通过 URI 访问产品资源 |

#### 1.3 普通对话功能

| 端点 | 功能 |
|------|------|
| `GET /ai/chat?query=xxx` | 普通对话，一次性返回完整回复 |
| `GET /ai/chat/stream?query=xxx` | 流式对话，逐字返回（SSE 格式） |

#### 1.4 提示词工程（Prompt Engineering）

| 端点 | 功能 |
|------|------|
| `GET /prompt/template` | 提示词模板（参数替换） |
| `GET /prompt/structured` | 结构化输出（自动映射为 Java 对象） |
| `GET /prompt/few-shot` | 少样本学习（Few-Shot Learning） |
| `GET /prompt/chain-of-thought` | 链式思考（Chain of Thought） |
| `GET /prompt/role` | 角色设定（System Prompt） |
| `GET /prompt/multi-step` | 多步骤任务分解 |
| `GET /prompt/format` | 输出格式控制（JSON/Markdown/表格） |

#### 1.5 会话记忆管理（Chat Memory）

| 端点 | 功能 |
|------|------|
| `POST /memory/chat` | 带记忆的对话 |
| `GET /memory/history` | 获取会话历史记录 |
| `DELETE /memory/clear` | 清除会话记忆 |
| `POST /memory/session` | 创建新会话 |
| `POST /memory/test-round` | 多轮对话测试 |
| `POST /memory/chat-with-system` | 带系统提示词的对话 |
| `GET /memory/sessions` | 获取所有活跃会话 |
| `POST /memory/role-play` | 角色扮演对话（带记忆） |

#### 1.6 结构化输出转换（Structured Output）

| 端点 | 功能 |
|------|------|
| `GET /structured/movie` | 电影信息结构化（Record 自动转换） |
| `GET /structured/company` | 公司信息结构化（嵌套对象） |
| `GET /structured/book` | 书籍信息（BeanOutputConverter） |
| `GET /structured/product` | 产品属性（MapOutputConverter） |
| `GET /structured/suggestions` | 建议列表（ListOutputConverter） |
| `POST /structured/code-review` | 代码审查结果结构化 |
| `GET /structured/api-doc` | API 文档生成 |

#### 1.7 本地 Tool Calling 演示

| 端点 | 功能 |
|------|------|
| `GET /tools/calculate` | 数学计算工具 |
| `GET /tools/weather` | 天气查询工具 |
| `GET /tools/datetime` | 日期时间工具 |
| `POST /tools/assistant` | 多工具组合使用 |
| `GET /tools/product` | 产品查询工具 |
| `GET /tools/file/read` | 文件读取工具 |
| `GET /tools/translate` | 翻译工具 |
| `POST /tools/travel` | 旅行规划助手 |
| `POST /tools/support` | 智能客服 |
| `POST /tools/code` | 代码助手 |

---

### 2. MCP Client Service 模块（端口 8081）

MCP Client 连接到 MCP Server，调用其工具对外提供服务：

#### 2.1 基础接口

| 端点 | 功能 |
|------|------|
| `GET /mcp-client/ask?question=xxx` | 使用 MCP 工具智能回答 |
| `GET /mcp-client/discover` | 发现 MCP Server 上的可用工具 |

#### 2.2 天气相关

| 端点 | 功能 |
|------|------|
| `GET /mcp-client/weather?city=xxx` | 查询天气 |
| `GET /mcp-client/weather/advice?city=xxx` | 获取天气出行建议 |

#### 2.3 产品相关

| 端点 | 功能 |
|------|------|
| `GET /mcp-client/product?id=xxx` | 查询产品信息 |
| `GET /mcp-client/products?category=xxx` | 按类别搜索产品 |
| `GET /mcp-client/stock?id=xxx&quantity=xxx` | 检查库存 |

#### 2.4 计算相关

| 端点 | 功能 |
|------|------|
| `GET /mcp-client/calculate?expression=xxx` | 数学计算 |

#### 2.5 时间相关

| 端点 | 功能 |
|------|------|
| `GET /mcp-client/time` | 获取当前时间 |
| `GET /mcp-client/days-until?date=xxx` | 计算距离目标日期天数 |

#### 2.6 综合场景

| 端点 | 功能 |
|------|------|
| `POST /mcp-client/assistant` | 智能助手（综合多工具） |
| `POST /mcp-client/shopping` | 购物助手 |
| `POST /mcp-client/travel` | 旅行规划助手 |

#### 2.7 状态监控

| 端点 | 功能 |
|------|------|
| `GET /mcp-client/status` | MCP Client 状态 |

---

## 启动步骤

### 1. 启动 MCP Server

```bash
cd mcp-server
mvn spring-boot:run
```

Server 启动后会监听端口 8888，并暴露 SSE 端点 `/sse`

### 2. 启动 MCP Client Service

```bash
cd mcp-client-service
mvn spring-boot:run
```

Client 启动后会：
- 连接到 MCP Server (localhost:8888)
- 自动发现 Server 上的所有 Tools
- 监听端口 8081 提供 REST API

---

## 工作原理

```
┌─────────────────────────────────────────────────────────────┐
│                     MCP Client Service                      │
│                     (端口: 8081)                            │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  ChatClient                                         │   │
│  │  ┌─────────────────────────────────────────────┐    │   │
│  │  │  用户提问: "北京天气怎么样？"                 │    │   │
│  │  │  ↓                                            │    │   │
│  │  │  AI 决定调用 get_weather 工具                 │    │   │
│  │  │  ↓                                            │    │   │
│  │  │  通过 ToolCallback 调用 MCP Server           │    │   │
│  │  └─────────────────────────────────────────────┘    │   │
│  └─────────────────────────────────────────────────────┘   │
│                           │                                  │
│                           │ SSE 协议                        │
│                           ▼                                  │
└─────────────────────────────────────────────────────────────┘
                           │
                           │ HTTP + SSE
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                        MCP Server                           │
│                     (端口: 8888)                            │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  @Tool                                            │   │
│  │  getWeather(city) {                                │   │
│  │    return weatherData;                              │   │
│  │  }                                                  │   │
│  └─────────────────────────────────────────────────────┘   │
│                           │                                  │
│                           │ 返回天气数据                      │
│                           ▼                                  │
└─────────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────┐
│                     MCP Client Service                      │
│  ┌─────────────────────────────────────────────────────┐   │
│  │  AI 生成最终回答:                                     │   │
│  │  "北京今天晴天，气温28°C，适宜出行"                   │   │
│  └─────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

---

## 测试示例

### MCP Server 测试

```bash
# 测试普通对话
curl "http://localhost:8888/ai/chat?query=你好"

# 测试流式对话
curl "http://localhost:8888/ai/chat/stream?query=讲个笑话"

# 测试提示词模板
curl "http://localhost:8888/prompt/template?language=Java&count=3"

# 测试会话记忆
curl -X POST "http://localhost:8888/memory/session"

# 测试结构化输出
curl "http://localhost:8888/structured/movie?title=Inception"

# 测试本地工具调用
curl "http://localhost:8888/tools/calculate?expression=15*23+7"

# 列出所有 MCP Tools
curl "http://localhost:8888/mcp/tools"

# 列出所有 MCP Resources
curl "http://localhost:8888/mcp/resources"
```

### MCP Client 测试

```bash
# 智能问答（自动调用工具）
curl "http://localhost:8081/mcp-client/ask?question=北京今天天气怎么样？"

# 发现可用工具
curl "http://localhost:8081/mcp-client/discover"

# 查询天气
curl "http://localhost:8081/mcp-client/weather?city=北京"

# 查询产品
curl "http://localhost:8081/mcp-client/product?id=P001"

# 搜索产品
curl "http://localhost:8081/mcp-client/products?category=手机"

# 检查库存
curl "http://localhost:8081/mcp-client/stock?id=P001&quantity=5"

# 数学计算
curl "http://localhost:8081/mcp-client/calculate?expression=15*23+7"

# 智能助手
curl -X POST "http://localhost:8081/mcp-client/assistant" \
  -H "Content-Type: application/json" \
  -d '{"question": "iPhone 15 Pro多少钱？买2台需要多少钱？"}'

# 购物助手
curl -X POST "http://localhost:8081/mcp-client/shopping" \
  -H "Content-Type: application/json" \
  -d '{"query": "我想买一部手机，推荐一下"}'

# 查看状态
curl "http://localhost:8081/mcp-client/status"
```

---

## 依赖关系

```
demo-springAi-parent (POM)
    ├── mcp-server (独立 Spring Boot 应用)
    │   ├── spring-ai-starter-mcp-server-webmvc
    │   ├── spring-ai-mcp-annotations
    │   └── spring-ai-starter-model-openai
    │
    └── mcp-client-service (独立 Spring Boot 应用)
        ├── spring-ai-starter-mcp-client
        └── spring-ai-starter-model-openai
```

---

## 配置说明

### MCP Server 配置

```yaml
server:
  port: 8888

spring:
  ai:
    openai:
      api-key: your-api-key
      base-url: your-base-url
      chat:
        model: qwen3.7-plus
    mcp:
      server:
        name: spring-ai-demo-mcp-server
        version: 1.0.0
        type: SYNC
        protocol: SSE
        annotation-scanner:
          enabled: true
        capabilities:
          tools: true
          resources: true
```

### MCP Client 配置

```yaml
server:
  port: 8081

spring:
  ai:
    openai:
      api-key: your-api-key
      base-url: your-base-url
      chat:
        model: qwen3.7-plus
    mcp:
      client:
        name: mcp-client-demo
        type: SYNC
        sse:
          connections:
            mcp-server:
              url: http://localhost:8888
              sse-endpoint: /sse
```

---

## 常见问题

### 1. MCP Client 无法连接 Server
- 确保 MCP Server 先启动（端口 8888）
- 检查防火墙设置
- 查看日志确认 SSE 端点是否正常

### 2. 工具调用失败
- 检查工具参数是否正确
- 查看 MCP Server 日志
- 确认 ToolCallbackProvider 正确注册

### 3. API Key 无效
- 检查 `application.yaml` 中的 API Key 是否正确
- 确认 Base URL 是否可访问

### 4. 端口冲突
- MCP Server 默认使用 8888
- MCP Client 默认使用 8081
- 可在 `application.yaml` 中修改端口

---

## 扩展建议

1. **添加更多工具**: 在 `McpController` 中添加新的 `@Tool` 方法
2. **连接真实数据库**: 使用 MySQL/Redis 替代内存数据
3. **添加安全认证**: 为 MCP Server 添加 JWT/OAuth2 认证
4. **使用 WebFlux**: 迁移到响应式编程提高性能
5. **添加监控**: 集成 Spring Boot Actuator + Prometheus
6. **多 MCP Server**: Client 可以同时连接多个 MCP Server

---

## 技术参考

- [Spring AI 官方文档](https://docs.spring.io/spring-ai/reference/)
- [MCP 协议规范](https://modelcontextprotocol.io/)
- [阿里云百炼平台](https://bailian.console.aliyun.com/)
