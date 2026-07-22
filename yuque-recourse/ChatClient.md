# ChatClient API 官方文档总结
> **原文链接**: [https://springdoc.cn/spring-ai/api/chatclient.html](https://springdoc.cn/spring-ai/api/chatclient.html)
>

## 1.1 ChatClient 概述
`ChatClient` 是 Spring AI 提供的**流式 API（Fluent API）**，用于与 AI 模型进行通信。它支持：

+ **同步编程模型** - 阻塞式调用等待完整响应
+ **流式编程模型** - 使用 Reactive Streams 逐字返回

### 核心特点
+ 提供流畅的 API 来构建传递给 AI 模型的 Prompt
+ Prompt 包含指导 AI 模型输出和行为的指令文本
+ 支持用户消息（User Message）和系统消息（System Message）
+ 支持提示词模板和占位符替换
+ 可配置模型名称、温度参数（Temperature）等选项

---

## 1.2 创建 ChatClient
### 方式一：使用自动配置的 Builder（推荐）
Spring Boot 自动配置会创建一个原型（prototype）作用域的 `ChatClient.Builder` bean：

```java
@RestController
class MyController {
    private final ChatClient chatClient;
    
    public MyController(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }
    
    @GetMapping("/ai")
    String generation(String userInput) {
        return this.chatClient.prompt()
            .user(userInput)
            .call()
            .content();
    }
}
```

### 方式二：程序化创建
```java
// 简单创建
ChatClient chatClient = ChatClient.create(chatModel);

// 使用 Builder 创建（更高级控制）
ChatClient chatClient = ChatClient
    .builder(chatModel)
    .defaultSystem("你是一个专业的乌龟养殖专家，帮助用户解决问题。")
    .build();
```

---

## 1.3 多模型支持
### 场景
+ 不同任务使用不同模型（复杂推理 vs 简单任务）
+ 实现故障转移机制
+ A/B 测试不同模型
+ 用户可选择模型
+ 组合专业模型（代码生成 + 创意内容）

### 配置多个 ChatClient
```java
@Configuration
class ChatClientConfig {
    
    @Bean
    ChatClient defaultChatClient(ChatClient.Builder builder) {
        return builder.build();
    }
    
    @Bean
    ChatClient customChatClient(ChatClient.Builder builder) {
        return builder.defaultSystem("你是一个有帮助的助手。").build();
    }
}
```

### 不同模型类型的 ChatClient
```java
@Configuration
public class ChatClientConfig {
    
    @Bean
    @Primary
    public ChatClient openAiChatClient(OpenAiChatModel chatModel, 
                                       ChatClientBuilderConfigurer configurer) {
        return buildChatClient(chatModel, configurer);
    }
    
    @Bean
    public ChatClient anthropicChatClient(AnthropicChatModel chatModel,
                                          ChatClientBuilderConfigurer configurer) {
        return buildChatClient(chatModel, configurer);
    }
}
```

---

## 1.4 ChatClient 流式 API
### 启动方式
`ChatClient` 提供三种 `prompt()` 方法：

| 方法 | 说明 |
| --- | --- |
| `prompt()` | 无参数，启动流式 API 构建 Prompt |
| `prompt(Prompt prompt)` | 传入已创建的 Prompt 实例 |
| `prompt(String content)` | 便捷方法，直接传入用户文本内容 |


---

## 1.5 响应类型
### 返回 ChatResponse（包含元数据）
```java
ChatResponse chatResponse = chatClient.prompt()
    .user("Tell me a joke")
    .call()
    .chatResponse();
```

`ChatResponse` 包含：

+ 多个生成结果（Generations）
+ Token 使用数量（计费依据）
+ 响应元数据

### 返回实体类（Entity）
```java
// 定义记录
record ActorFilms(String actor, List<String> movies) {}

// 映射为实体
ActorFilms actorFilms = chatClient.prompt()
    .user("Generate the filmography for a random actor.")
    .call()
    .entity(ActorFilms.class);

// 返回集合
List<ActorFilms> actorFilms = chatClient.prompt()
    .user("Generate the filmography of 5 movies for Tom Hanks and Bill Murray.")
    .call()
    .entity(new ParameterizedTypeReference<List<ActorFilms>>() {});
```

### EntityParamSpec 高级配置
```java
// 使用 Provider 原生结构化输出
ActorFilms actorFilms = chatClient.prompt()
    .user("Generate the filmography for a random actor.")
    .call()
    .entity(ActorFilms.class, spec -> spec.useProviderStructuredOutput());

// 启用 Schema 验证与重试
ActorFilms actorFilms = chatClient.prompt()
    .user("Generate the filmography for a random actor.")
    .call()
    .entity(ActorFilms.class, spec -> spec.validateSchema());

// 组合使用
ActorFilms actorFilms = chatClient.prompt()
    .user("Generate the filmography for a random actor.")
    .call()
    .entity(ActorFilms.class, spec -> spec
        .useProviderStructuredOutput()
        .validateSchema());
```

---

## 1.6 流式响应
```java
Flux<String> output = chatClient.prompt()
    .user("Tell me a joke")
    .stream()
    .content();

// 流式返回 ChatResponse
Flux<ChatResponse> chatResponse = chatClient.prompt()
    .user("Tell me a joke")
    .stream()
    .chatResponse();
```

---

## 1.7 提示词模板（Prompt Templates）
```java
String answer = ChatClient.create(chatModel).prompt()
    .user(u -> u
        .text("Tell me the names of 5 movies whose soundtrack was composed by {composer}")
        .param("composer", "John Williams"))
    .call()
    .content();
```

### 自定义模板渲染器
默认使用 StringTemplate 引擎，支持自定义分隔符：

```java
String answer = ChatClient.create(chatModel).prompt()
    .user(u -> u
        .text("Tell me the names of 5 movies whose soundtrack was composed by <composer>")
        .param("composer", "John Williams"))
    .templateRenderer(StTemplateRenderer.builder()
        .startDelimiterToken('<')
        .endDelimiterToken('>')
        .build())
    .call()
    .content();
```

---

## 1.8 call() 返回值选项
| 方法 | 返回类型 | 说明 |
| --- | --- | --- |
| `content()` | `String` | 返回字符串内容 |
| `chatResponse()` | `ChatResponse` | 返回包含多代和元数据的完整响应 |
| `chatClientResponse()` | `ChatClientResponse` | 包含 ChatResponse 和 ChatClient 执行上下文 |
| `entity(Class<T>)` | `T` | 映射为指定实体类型 |
| `entity(ParameterizedTypeReference<T>)` | `T` | 支持泛型集合 |
| `responseEntity(Class<T>)` | `ResponseEntity<T>` | 同时返回 ChatResponse 和实体 |


---

## 1.9 Advisor 机制
Advisor 是围绕 ChatClient 调用的拦截器，用于：

+ 记录日志
+ 验证输入/输出
+ 重试机制
+ 加载对话记忆
+ RAG（检索增强生成）



### 内置 Advisor
| Advisor | 功能 |
| --- | --- |
| `MessageChatMemoryAdvisor` | 在 Prompt 中添加对话历史 |
| `PromptChatMemoryAdvisor` | 维护 Prompt 中的对话记忆 |
| `LoggerAdvisor` | 记录请求和响应日志 |


### 使用示例
```java
ChatClient chatClient = chatClientBuilder
    .defaultAdvisors(
        new MessageChatMemoryAdvisor(chatMemory),
        new LoggerAdvisor())
    .build();

// 单次调用添加 Advisor
String content = chatClient.prompt()
    .advisors(new SimpleLoggerAdvisor())
    .user(userInput)
    .call()
    .content();
```

---

## 1.10 聊天记忆存储
支持多种存储方案：

+ `InMemoryChatMemoryRepository` - 内存存储
+ `JdbcChatMemoryRepository` - JDBC 关系型数据库
+ `CassandraChatMemoryRepository` - Cassandra
+ `Neo4jChatMemoryRepository` - Neo4j 图数据库

---

## 1.11 实现说明与注意事项
### 编程模型混合
`ChatClient` 融合了命令式与响应式编程模型：

1. **HTTP 客户端配置**：需要同时配置 `RestClient` 和 `WebClient`
2. **Spring Boot 3.4 缺陷**：必须设置 `spring.http.client.factory=jdk`，默认 "reactor" 会导致异常
3. **流式传输**：仅通过响应式技术栈支持，命令式应用需引入 `spring-boot-starter-webflux`
4. **非流式传输**：仅通过 Servlet 技术栈支持，响应式应用需引入 `spring-boot-starter-web`
5. **工具调用**：采用命令式设计，会导致工作流阻塞

---

# 
