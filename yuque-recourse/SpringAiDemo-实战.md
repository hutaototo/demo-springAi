# SpringAiDemo-实战
> 本文档基于实际项目代码，提供 Spring AI 各功能的完整实战示例，适合初学者学习和实操。
>

---

## 前置基础配置
在开始学习各功能模块之前，需要完成以下基础配置。

### 1. 父项目 POM 配置
**文件**: `pom.xml` (根目录)

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
                             https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    
    <!-- Spring Boot 父项目 -->
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.1.0</version>
    </parent>
    <!-- 项目信息 -->
    <groupId>com.ht</groupId>
    <artifactId>demo-springAi-parent</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <packaging>pom</packaging>
    <!-- 子模块 -->
    <modules>
        <module>mcp-server</module>
        <module>mcp-client-service</module>
    </modules>
    <properties>
        <java.version>17</java.version>
        <spring-ai.version>2.0.0</spring-ai.version>
    </properties>
    <!-- Spring AI BOM 管理 -->
    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.ai</groupId>
                <artifactId>spring-ai-bom</artifactId>
                <version>${spring-ai.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>
    <!-- 公共依赖 -->
    <dependencies>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
    </dependencies>
</project>

```

**关键说明**:

+ `packaging` 设置为 `pom`，表示这是父项目
+ `spring-ai.version` 使用 2.0.0 版本
+ 通过 `spring-ai-bom` 统一管理 Spring AI 依赖版本

---

### 2. MCP Server 模块配置
#### 2.1 POM 依赖
**文件**: `mcp-server/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
                             https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    
    <parent>
        <groupId>com.ht</groupId>
        <artifactId>demo-springAi-parent</artifactId>
        <version>0.0.1-SNAPSHOT</version>
    </parent>
    <artifactId>mcp-server</artifactId>
    <dependencies>
        <!-- Spring Boot Web -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <!-- Spring AI OpenAI -->
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-starter-model-openai</artifactId>
        </dependency>
        <!-- MCP Server 支持 -->
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-starter-mcp-server-webmvc</artifactId>
        </dependency>
        <!-- MCP 注解 -->
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-mcp-annotations</artifactId>
        </dependency>
        <!-- MySQL (可选) -->
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>
    </dependencies>
    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>

```

#### 2.2 应用配置文件
**文件**: `mcp-server/src/main/resources/application.yaml`

```yaml
server:
  port: 8888

spring:
  application:
    name: mcp-server
  ai:
    openai:
      # 你的 API Key（需要替换）
      api-key: sk-your-api-key-here
      # 如果使用阿里云百炼，使用兼容模式 endpoint
      base-url: https://llm-kxyljet35zd5rw34.cn-beijing.maas.aliyuncs.com/compatible-mode/v1
      chat:
        model: qwen3.7-plus  # 或其他模型如 gpt-4
    
    mcp:
      server:
        name: spring-ai-demo-mcp-server
        version: 1.0.0
        type: SYNC
        protocol: SSE  # 使用 SSE 协议便于 Client 连接
        stdio: false
        annotation-scanner:
          enabled: true  # 启用注解扫描
        capabilities:
          tools: true
          resources: true
          prompts: true
          completions: true
          logging: true

# 日志配置
logging:
  level:
    org.springframework.ai.mcp: DEBUG
    io.modelcontextprotocol: DEBUG
    com.ht.demospringai: DEBUG
```

**配置说明**:

| 配置项 | 说明 |
| --- | --- |
| `api-key` | 你的 OpenAI API Key 或兼容服务 Key |
| `base-url` | API 基础地址，阿里云百炼使用兼容模式 |
| `model` | 模型名称，如 qwen3.7-plus、gpt-4 |
| `protocol` | MCP 协议，SSE 适合 Web 场景 |
| `annotation-scanner.enabled` | 自动扫描 @McpTool 等注解 |


#### 2.3 ChatClient Bean 配置
**文件**: `mcp-server/src/main/java/com/ht/demospringai/config/ChatConfig.java`

```java
package com.ht.demospringai.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class ChatConfig {

    /**
     * 配置 ChatClient Bean
     * 这是所有 AI 功能的基础，会被注入到各个 Controller 中
     */
    @Bean
    public ChatClient chatClient(OpenAiChatModel model) {
        log.info("初始化 ChatClient...");
        
        // 方式1：简单创建
        return ChatClient.create(model);
        
        // 方式2：使用 Builder 进行高级配置（可选）
        // return ChatClient.builder(model)
        //        .defaultSystem("你是一个专业的 AI 助手")  // 默认系统提示词
        //        .build();
    }
}
```

---

### 3. MCP Client Service 模块配置
#### 3.1 POM 依赖
**文件**: `mcp-client-service/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
                             https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    
    <parent>
        <groupId>com.ht</groupId>
        <artifactId>demo-springAi-parent</artifactId>
        <version>0.0.1-SNAPSHOT</version>
    </parent>
    <artifactId>mcp-client-service</artifactId>
    <dependencies>
        <!-- Spring Boot Web -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <!-- Spring AI OpenAI -->
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-starter-model-openai</artifactId>
        </dependency>
        <!-- MCP Client 支持 -->
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-starter-mcp-client</artifactId>
        </dependency>
    </dependencies>
    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>

```

#### 3.2 应用配置文件
**文件**: `mcp-client-service/src/main/resources/application.yaml`

```yaml
server:
  port: 8081  # Client 使用不同端口

spring:
  application:
    name: mcp-client-service
  ai:
    openai:
      # 同样需要配置 API Key
      api-key: sk-your-api-key-here
      base-url: https://llm-kxyljet35zd5rw34.cn-beijing.maas.aliyuncs.com/compatible-mode/v1
      chat:
        model: qwen3.7-plus
    
    mcp:
      client:
        name: mcp-client-demo
        version: 1.0.0
        type: SYNC
        request-timeout: 30s
        toolcallback:
          enabled: true
        # 关键配置：连接到 MCP Server
        sse:
          connections:
            mcp-server:
              url: http://localhost:8888  # MCP Server 地址
              sse-endpoint: /sse          # SSE 端点

logging:
  level:
    org.springframework.ai.mcp: DEBUG
    com.ht.mcpclient: DEBUG
```

---

### 4. 获取 API Key
#### 方式1：阿里云百炼（推荐国内用户）
1. 访问 [阿里云百炼](https://bailian.console.aliyun.com/)
2. 创建应用获取 API Key
3. 使用兼容模式 endpoint：`https://<your-app-id>.cn-beijing.maas.aliyuncs.com/compatible-mode/v1`

#### 方式2：OpenAI 官方
1. 访问 [OpenAI Platform](https://platform.openai.com/)
2. 在 API Keys 页面创建新 Key
3. base-url 使用默认值或 `https://api.openai.com/v1`

#### 方式3：其他兼容服务
+ 智谱 AI、Moonshot、DeepSeek 等都提供 OpenAI 兼容接口
+ 配置对应的 base-url 和 api-key 即可

---

### 5. 目录结构规范
创建项目时遵循以下目录结构：

```plain
demo-springAi-parent/
├── pom.xml                                    # 父 POM
├── mcp-server/                                # Server 模块
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/ht/demospringai/
│       │   │   ├── DemoSpringAiApplication.java
│       │   │   ├── config/
│       │   │   │   ├── ChatConfig.java        # ChatClient 配置
│       │   │   │   └── McpServerConfig.java   # MCP 配置
│       │   │   └── controller/
│       │   │       ├── ChatController.java
│       │   │       ├── PromptController.java
│       │   │       └── ...
│       │   └── resources/
│       │       └── application.yaml
│       └── test/
│
└── mcp-client-service/                        # Client 模块
    ├── pom.xml
    └── src/
        ├── main/
        │   ├── java/com/ht/mcpclient/
        │   │   ├── McpClientServiceApplication.java
        │   │   └── controller/
        │   │       └── McpClientController.java
        │   └── resources/
        │       └── application.yaml
        └── test/
```

---

### 6. 编译和启动检查清单
在运行实战代码前，请确认：

- [ ] 已安装 JDK 17+
- [ ] 已安装 Maven 3.8+
- [ ] 已配置有效的 API Key
- [ ] 端口 8888 和 8081 未被占用
- [ ] 网络可以访问 AI 服务

**验证命令**:

```bash
# 检查 Java 版本
java -version

# 检查 Maven 版本
mvn -version

# 检查端口占用（Mac/Linux）
lsof -i :8888
lsof -i :8081
```

---

## 项目结构
```plain
demo-springAi-parent/          # 父项目
├── mcp-server/                # MCP Server 模块（端口 8888）
│   ├── ChatController         # ChatClient 示例
│   ├── PromptController       # Prompt 示例
│   ├── StructuredOutputController  # 结构化输出示例
│   ├── ChatMemoryController   # 记忆功能示例
│   ├── ToolController         # Tool Calling 示例
│   └── McpController          # MCP 工具示例
│
└── mcp-client-service/        # MCP Client 模块（端口 8081）
    └── McpClientController    # MCP Client 调用示例
```

---

## 一、ChatClient 实战
### 1.1 基础对话
**代码示例** (`ChatController.java`):

```java
@Slf4j
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class ChatController {

    private final ChatClient chatClient;

    /**
     * 普通对话 - 一次性返回完整回复
     * GET /ai/chat?query=你好
     */
    @RequestMapping(value = "/chat", produces = "text/html;charset=utf-8")
    public String chat(String query) {
        log.debug("用户说：{}", query);
        return chatClient.prompt()
                .user(query)
                .call().content();
    }
}
```

**测试命令**:

```bash
curl "http://localhost:8888/ai/chat?query=你好"
```

### 1.2 流式对话
```java
/**
 * 流式对话 - 逐字返回，适合打字机效果
 * GET /ai/chat/stream?query=你好
 */
@GetMapping(value = "/chat/stream", produces = "text/event-stream;charset=utf-8")
public Flux<String> chatStream(@RequestParam String query) {
    log.debug("用户流式提问：{}", query);
    return chatClient.prompt()
            .user(query)
            .stream()
            .content();
}
```

**测试命令**:

```bash
curl "http://localhost:8888/ai/chat/stream?query=你好"
```

---

## 二、Prompt 实战
### 2.1 提示词模板
**代码示例** (`PromptController.java`):

```java
/**
 * 提示词模板 - 使用占位符动态生成
 * GET /prompt/template?language=Java&count=3
 */
@GetMapping(value = "/template", produces = "text/html;charset=utf-8")
public String promptTemplate(
        @RequestParam String language,
        @RequestParam(defaultValue = "3") Integer count) {
    
    return chatClient.prompt()
            .user(user -> user
                    .text("请为 {language} 编程语言生成 {count} 个最佳实践建议")
                    .param("language", language)
                    .param("count", count.toString()))
            .call()
            .content();
}
```

**测试命令**:

```bash
curl "http://localhost:8888/prompt/template?language=Java&count=3"
```

### 2.2 少样本学习（Few-Shot）
```java
/**
 * 少样本学习 - 通过示例教会 AI 理解任务
 * GET /prompt/few-shot?text=这个产品太棒了
 */
@GetMapping(value = "/few-shot", produces = "text/html;charset=utf-8")
public String fewShotLearning(@RequestParam String text) {
    String fewShotPrompt = """
            请分析以下文本的情感倾向（正面/负面/中性）。

            示例1：
            文本：这家餐厅的服务非常周到，菜品也很美味。
            情感：正面

            示例2：
            文本：快递延迟了三天，包装也破损了。
            情感：负面

            示例3：
            文本：今天天气晴朗，气温25度。
            情感：中性

            现在分析：
            文本：{text}
            情感：
            """;

    return chatClient.prompt()
            .user(user -> user.text(fewShotPrompt).param("text", text))
            .call()
            .content();
}
```

### 2.3 链式思考（Chain of Thought）
```java
/**
 * 链式思考 - 引导 AI 逐步推理
 * GET /prompt/chain-of-thought?question=一个长方形长10米，宽5米，求面积
 */
@GetMapping(value = "/chain-of-thought", produces = "text/html;charset=utf-8")
public String chainOfThought(@RequestParam String question) {
    String cotPrompt = """
            请按照以下步骤解答问题：
            1. 首先识别已知条件
            2. 然后确定适用的公式或方法
            3. 最后计算并给出答案

            问题：{question}

            请逐步思考并回答。
            """;

    return chatClient.prompt()
            .user(user -> user.text(cotPrompt).param("question", question))
            .call()
            .content();
}
```

### 2.4 角色设定
```java
/**
 * 角色设定 - 使用不同角色风格回答问题
 * GET /prompt/role?role=teacher&content=解释什么是依赖注入
 */
@GetMapping(value = "/role", produces = "text/html;charset=utf-8")
public String roleBasedPrompt(
        @RequestParam String role,
        @RequestParam String content) {
    
    String systemPrompt = switch (role.toLowerCase()) {
        case "teacher" -> "你是一位耐心的老师，用简单易懂的方式解释概念。";
        case "expert" -> "你是一位技术专家，提供深入详细的技术解释。";
        case "poet" -> "你是一位诗人，用优美、富有意境的语言来表达。";
        default -> "你是一个有帮助的助手。";
    };

    return chatClient.prompt()
            .system(systemPrompt)
            .user(content)
            .call()
            .content();
}
```

---

## 三、结构化输出实战
### 3.1 使用 entity() 方法（推荐）
**代码示例** (`StructuredOutputController.java`):

```java
/**
 * 基础实体映射 - 使用 Record 自动转换
 * GET /structured/movie?title=Inception
 */
@GetMapping("/movie")
public MovieResponse getMovieInfo(@RequestParam String title) {
    // 使用 Record 定义目标结构
    record MovieInfo(String title, String director, int year, 
                     double rating, List<String> genres) {}

    MovieInfo movie = chatClient.prompt()
            .user("请提供电影 '" + title + "' 的详细信息")
            .call()
            .entity(MovieInfo.class);

    return new MovieResponse(movie.title(), movie.director(), 
            movie.year(), movie.rating(), movie.genres());
}

// 响应类定义
public record MovieResponse(String title, String director, int year, 
                           double rating, List<String> genres) {}
```

**测试命令**:

```bash
curl "http://localhost:8888/structured/movie?title=Inception"
```

**响应示例**:

```json
{
  "title": "Inception",
  "director": "Christopher Nolan",
  "year": 2010,
  "rating": 8.8,
  "genres": ["Sci-Fi", "Action", "Thriller"]
}
```

### 3.2 嵌套复杂对象
```java
/**
 * 嵌套复杂对象映射
 * GET /structured/company?name=Apple
 */
@GetMapping("/company")
public CompanyResponse getCompanyInfo(@RequestParam String name) {
    // 嵌套 Record 定义
    record Address(String street, String city, String country, String zipCode) {}
    record Employee(String name, String position, String department) {}
    record CompanyInfo(
            String name, String industry, int foundedYear,
            Address headquarters, List<Employee> keyEmployees, double marketCap) {}

    CompanyInfo company = chatClient.prompt()
            .user("提供公司 '" + name + "' 的详细信息")
            .call()
            .entity(CompanyInfo.class);

    return new CompanyResponse(...);
}
```

### 3.3 显式使用 BeanOutputConverter
```java
/**
 * BeanOutputConverter - 显式使用转换器
 * GET /structured/book?title=三体
 */
@GetMapping("/book")
public BookResponse getBookInfo(@RequestParam String title) {
    record BookInfo(String title, String author, int publishYear, 
                    String isbn, List<String> tags) {}

    // 创建转换器
    BeanOutputConverter<BookInfo> converter = new BeanOutputConverter<>(BookInfo.class);
    
    // 获取格式说明（自动生成的 JSON Schema）
    String format = converter.getFormat();
    
    // 调用 AI
    String content = chatClient.prompt()
            .user("请推荐一本书 '" + title + "'，格式要求：" + format)
            .call()
            .content();

    // 手动转换
    BookInfo book = converter.convert(content);
    return new BookResponse(...);
}
```

---

## 四、Chat Memory 实战
### 4.1 基础对话记忆
**代码示例** (`ChatMemoryController.java`):

```java
@Slf4j
@RestController
@RequestMapping("/memory")
@RequiredArgsConstructor
public class ChatMemoryController {

    private final ChatClient chatClient;
    
    // 内存存储的会话记忆
    private final Map<String, ChatMemory> sessionMemories = new ConcurrentHashMap<>();

    /**
     * 基础对话记忆 - 使用 Advisor 自动管理
     * POST /memory/chat?sessionId=123
     * Body: { "message": "你好，我叫张三" }
     */
    @PostMapping("/chat")
    public Map<String, Object> chatWithMemory(
            @RequestParam String sessionId,
            @RequestBody ChatRequest request) {
        
        // 获取或创建该会话的记忆
        ChatMemory chatMemory = sessionMemories.computeIfAbsent(sessionId, k -> {
            return MessageWindowChatMemory.builder()
                    .chatMemoryRepository(new InMemoryChatMemoryRepository())
                    .maxMessages(10)  // 保留最近10条消息
                    .build();
        });

        // 使用 Advisor 自动管理记忆
        String response = chatClient.prompt()
                .advisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .advisors(advisor -> advisor.param("chat_memory_conversation_id", sessionId))
                .user(request.message())
                .call()
                .content();

        return Map.of(
                "sessionId", sessionId,
                "response", response
        );
    }

    public record ChatRequest(String message) {}
}
```

**测试命令**:

```bash
# 第一轮对话
curl -X POST "http://localhost:8888/memory/chat?sessionId=123" \
  -H "Content-Type: application/json" \
  -d '{"message": "你好，我叫张三"}'

# 第二轮对话（AI 会记住名字）
curl -X POST "http://localhost:8888/memory/chat?sessionId=123" \
  -H "Content-Type: application/json" \
  -d '{"message": "我叫什么名字？"}'
```

### 4.2 获取会话历史
```java
/**
 * 获取会话历史记录
 * GET /memory/history?sessionId=123
 */
@GetMapping("/history")
public Map<String, Object> getSessionHistory(@RequestParam String sessionId) {
    ChatMemory chatMemory = sessionMemories.get(sessionId);
    List<Message> messages = chatMemory.get(sessionId);
    
    List<Map<String, String>> formattedMessages = messages.stream()
            .map(msg -> Map.of(
                    "role", msg.getMessageType().name().toLowerCase(),
                    "content", msg.getText()
            ))
            .toList();

    return Map.of(
            "sessionId", sessionId,
            "messageCount", messages.size(),
            "messages", formattedMessages
    );
}
```

### 4.3 创建新会话
```java
/**
 * 创建新会话
 * POST /memory/session
 */
@PostMapping("/session")
public Map<String, Object> createSession() {
    String sessionId = UUID.randomUUID().toString().substring(0, 8);
    
    ChatMemory chatMemory = MessageWindowChatMemory.builder()
            .chatMemoryRepository(new InMemoryChatMemoryRepository())
            .maxMessages(20)
            .build();

    sessionMemories.put(sessionId, chatMemory);

    return Map.of(
            "sessionId", sessionId,
            "status", "created",
            "message", "新会话已创建"
    );
}
```

---

## 五、Tool Calling 实战
### 5.1 定义工具类
**代码示例** (`ToolController.java`):

```java
/**
 * 计算工具类 - 使用 @Tool 注解
 */
public static class CalculatorTool {

    @Tool(name = "calculate", description = "执行数学计算表达式")
    public double calculate(
            @ToolParam(description = "数学表达式，如: 15*23+7") String expression) {
        log.info("执行计算: {}", expression);
        return evaluateExpression(expression);
    }

    private double evaluateExpression(String expr) {
        // 实现表达式计算逻辑
        // ...
    }
}
```

### 5.2 使用工具
```java
@Slf4j
@RestController
@RequestMapping("/tools")
public class ToolController {

    private final ChatClient chatClient;

    /**
     * 使用计算工具
     * GET /tools/calculate?expression=15*23+7
     */
    @GetMapping(value = "/calculate", produces = "text/html;charset=utf-8")
    public String calculate(@RequestParam String expression) {
        return chatClient.prompt()
                .user("请计算: " + expression)
                .tools(new CalculatorTool())  // 注册工具
                .call()
                .content();
    }
}
```

**测试命令**:

```bash
curl "http://localhost:8888/tools/calculate?expression=15*23+7"
```

### 5.3 多工具组合
```java
/**
 * 天气工具类
 */
public static class WeatherTool {
    
    @Tool(name = "getWeather", description = "获取指定城市的当前天气信息")
    public WeatherInfo getWeather(
            @ToolParam(description = "城市名称") String city) {
        // 实现天气查询逻辑
        return new WeatherInfo(city, "晴天", 25, "40%", "2级");
    }

    public record WeatherInfo(String city, String condition, 
                             int temperature, String humidity, String windLevel) {}
}

/**
 * 多工具组合使用
 * POST /tools/assistant
 * Body: {"question": "北京今天天气怎么样？适合出门吗？"}
 */
@PostMapping(value = "/assistant", produces = "text/html;charset=utf-8")
public String assistant(@RequestBody Map<String, String> request) {
    String question = request.getOrDefault("question", "你好");
    
    return chatClient.prompt()
            .system("你是一个智能助手，可以查询天气、计算数学问题。")
            .user(question)
            .tools(new WeatherTool(), new CalculatorTool())  // 多个工具
            .call()
            .content();
}
```

---

## 六、MCP 实战
### 6.1 MCP Server 配置
**配置文件** (`application.yaml`):

```yaml
server:
  port: 8888

spring:
  ai:
    mcp:
      server:
        name: spring-ai-demo-mcp-server
        version: 1.0.0
        type: SYNC
        protocol: SSE  # 使用 SSE 协议
        stdio: false
        annotation-scanner:
          enabled: true
        capabilities:
          tools: true
          resources: true
          prompts: true
```

### 6.2 定义 MCP 工具
**代码示例** (`McpController.java`):

```java
@Slf4j
@RestController
@RequestMapping("/mcp")
public class McpController {

    // ==================== MCP Tool 定义 ====================
    
    @Tool(name = "calculator_add", description = "将两个数字相加")
    public double add(
            @ToolParam(description = "第一个数字", required = true) double a,
            @ToolParam(description = "第二个数字", required = true) double b) {
        log.info("MCP Tool [calculator_add] 被调用: {} + {}", a, b);
        return a + b;
    }

    @Tool(name = "get_weather", description = "获取指定城市的当前天气信息")
    public WeatherInfo getWeather(
            @ToolParam(description = "城市名称", required = true) String city) {
        // 实现天气查询
        return new WeatherInfo(city, "晴天", 28, "25%", "3级", "适宜出行");
    }

    @Tool(name = "get_product_by_id", description = "根据产品ID查询产品详细信息")
    public Product getProductById(
            @ToolParam(description = "产品ID", required = true) String productId) {
        // 实现产品查询
        return PRODUCT_DB.getOrDefault(productId, 
                new Product(productId, "未知产品", "未知类别", 0.0, 0));
    }

    // 数据记录类
    public record Product(String id, String name, String category, 
                         double price, int stock) {}
    public record WeatherInfo(String city, String condition, int temperature,
                             String humidity, String windLevel, String advice) {}
}
```

### 6.3 注册 MCP 工具
**配置类** (`McpServerConfig.java`):

```java
@Configuration
public class McpServerConfig {

    @Bean
    public ToolCallbackProvider mcpTools(McpController mcpController) {
        log.info("正在注册 MCP Tools...");
        return MethodToolCallbackProvider.builder()
                .toolObjects(mcpController)
                .build();
    }
}
```

### 6.4 MCP Client 连接
**配置文件** (`mcp-client-service/application.yaml`):

```yaml
server:
  port: 8081

spring:
  ai:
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

### 6.5 MCP Client 使用工具
**代码示例** (`McpClientController.java`):

```java
@Slf4j
@RestController
@RequestMapping("/mcp-client")
public class McpClientController {

    private final ChatClient chatClient;
    private final ToolCallbackProvider toolCallbackProvider;

    public McpClientController(
            ChatClient.Builder chatClientBuilder,
            ToolCallbackProvider toolCallbackProvider) {
        this.chatClient = chatClientBuilder.build();
        this.toolCallbackProvider = toolCallbackProvider;
    }

    /**
     * 使用 MCP 工具回答问题
     * GET /mcp-client/ask?question=北京今天天气怎么样？
     */
    @GetMapping(value = "/ask", produces = "text/html;charset=utf-8")
    public String askWithMcpTools(@RequestParam String question) {
        // 获取所有 MCP Server 提供的工具
        List<ToolCallback> tools = new ArrayList<>();
        for (ToolCallback tool : toolCallbackProvider.getToolCallbacks()) {
            tools.add(tool);
        }

        return chatClient.prompt()
                .system("你是一个智能助手，可以使用各种工具来回答问题。")
                .user(question)
                .tools(tools)  // 使用从 MCP Server 发现的工具
                .call()
                .content();
    }

    /**
     * 发现 MCP Server 上的可用工具
     * GET /mcp-client/discover
     */
    @GetMapping("/discover")
    public Map<String, Object> discoverTools() {
        List<Map<String, Object>> allTools = new ArrayList<>();

        for (ToolCallback tool : toolCallbackProvider.getToolCallbacks()) {
            Map<String, Object> toolInfo = new HashMap<>();
            toolInfo.put("name", tool.getToolDefinition().name());
            toolInfo.put("description", tool.getToolDefinition().description());
            allTools.add(toolInfo);
        }

        return Map.of(
                "totalTools", allTools.size(),
                "tools", allTools
        );
    }
}
```

**测试命令**:

```bash
# 1. 先启动 MCP Server（端口 8888）
cd mcp-server && mvn spring-boot:run

# 2. 再启动 MCP Client（端口 8081）
cd mcp-client-service && mvn spring-boot:run

# 3. 发现可用工具
curl "http://localhost:8081/mcp-client/discover"

# 4. 使用 MCP 工具回答问题
curl "http://localhost:8081/mcp-client/ask?question=北京今天天气怎么样？"
```

---

## 快速启动指南
### 1. 编译项目
```bash
cd demo-springAi-parent
mvn clean install
```

### 2. 启动 MCP Server
```bash
cd mcp-server
mvn spring-boot:run
```

### 3. 启动 MCP Client（可选）
```bash
cd mcp-client-service
mvn spring-boot:run
```

### 4. 测试接口
```bash
# ChatClient
curl "http://localhost:8888/ai/chat?query=你好"

# Prompt
curl "http://localhost:8888/prompt/template?language=Java&count=3"

# 结构化输出
curl "http://localhost:8888/structured/movie?title=Inception"

# 记忆功能
curl -X POST "http://localhost:8888/memory/chat?sessionId=123" \
  -H "Content-Type: application/json" \
  -d '{"message": "你好"}'

# Tool Calling
curl "http://localhost:8888/tools/calculate?expression=15*23+7"

# MCP Tools
curl "http://localhost:8888/mcp/tools"
```

---

## 注意事项
1. **API Key**: 确保在 `application.yaml` 中配置了有效的 OpenAI API Key
2. **端口冲突**: 
    - MCP Server 使用 8888
    - MCP Client 使用 8081
3. **启动顺序**: 先启动 MCP Server，再启动 MCP Client
4. **内存存储**: 示例使用内存存储会话，重启后数据会丢失
5. **生产环境**: 建议使用数据库存储 ChatMemory

---

## 扩展学习
+ 查看每个 Controller 的完整代码了解详细实现
+ 尝试修改提示词模板观察不同输出
+ 添加新的工具类扩展功能
+ 尝试连接外部 MCP Server

