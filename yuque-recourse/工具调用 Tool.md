# 工具调用（Tool Calling）官方文档总结
> **原文链接**: [https://springdoc.cn/spring-ai/api/tools.html](https://springdoc.cn/spring-ai/api/tools.html)
>

## 5.1 概述
**工具调用（Tool Calling）** 是 Spring AI 提供的让 AI 模型调用外部功能的能力，使 AI 能够：

+ 获取实时信息（天气、股价、新闻等）
+ 执行计算和数据分析
+ 操作外部系统（数据库、API、文件系统等）
+ 扩展 AI 的能力边界

### 核心概念
| 概念 | 说明 |
| --- | --- |
| **Tool（工具）** | AI 可调用的外部函数/服务 |
| **Tool Callback** | 工具的回调接口，定义工具的执行逻辑 |
| **Tool Calling Manager** | 管理工具调用的核心组件 |
| **Tool Callback Resolver** | 解析和查找工具的实现 |


---

## 5.2 定义工具
### 方式一：使用 @Tool 注解（推荐）
```java
@Component
public class WeatherTools {
    
    @Tool(name = "getWeather", description = "获取指定城市的当前天气")
    public String getWeather(@ToolParam(description = "城市名称") String city) {
        // 调用天气 API
        return "北京当前天气：晴天，25°C";
    }
    
    @Tool(name = "calculate", description = "执行数学计算")
    public double calculate(@ToolParam(description = "数学表达式") String expression) {
        // 执行计算
        return eval(expression);
    }
}
```

### 方式二：使用 ToolCallback 接口
```java
@Bean
public ToolCallback weatherToolCallback() {
    return new ToolCallback() {
        @Override
        public String getName() {
            return "getWeather";
        }
        
        @Override
        public String getDescription() {
            return "获取指定城市的当前天气";
        }
        
        @Override
        public String call(String input) {
            // 解析输入并执行
            return "天气信息...";
        }
    };
}
```

---

## 5.3 启用工具调用
### 在 ChatClient 中启用
```java
@Bean
public ChatClient chatClient(ChatClient.Builder builder, 
                              List<ToolCallback> toolCallbacks) {
    return builder
        .defaultTools(toolCallbacks.toArray(new ToolCallback[0]))
        .build();
}
```

### 单次调用启用工具
```java
String response = chatClient.prompt()
    .user("北京今天天气怎么样？")
    .tools(weatherToolCallback)  // 启用特定工具
    .call()
    .content();
```

---

## 5.4 工具调用执行模式
### 框架控制执行（默认）
AI 决定调用工具，框架自动执行并返回结果：

```java
String response = chatClient.prompt()
    .user("计算 15 * 23 + 7")
    .tools(calculatorTool)
    .call()
    .content();
// AI 会自动调用 calculator 工具并返回计算结果
```

### 用户控制执行
AI 返回工具调用请求，由用户决定是否执行：

```java
ChatResponse response = chatClient.prompt()
    .user("查询北京的天气")
    .tools(weatherTool)
    .call()
    .chatResponse();

// 检查是否有工具调用请求
if (response.hasToolCalls()) {
    ToolCall toolCall = response.getToolCalls().get(0);
    // 用户决定是否执行
    String result = executeTool(toolCall);
    // 将结果返回给 AI
    String finalResponse = chatClient.prompt()
        .user("查询北京的天气")
        .tools(weatherTool)
        .toolResult(toolCall.getId(), result)
        .call()
        .content();
}
```

---

## 5.5 工具回调解析器
### 自定义工具解析
```java
@Bean
public ToolCallbackResolver toolCallbackResolver(List<FunctionCallback> toolCallbacks) {
    StaticToolCallbackResolver staticResolver = new StaticToolCallbackResolver(toolCallbacks);
    return new DelegatingToolCallbackResolver(List.of(staticResolver));
}
```

### 动态工具注册
```java
@Component
public class DynamicToolRegistry {
    
    @Autowired
    private ToolCallbackResolver resolver;
    
    public void registerTool(ToolCallback tool) {
        // 动态注册新工具
        ((MutableToolCallbackResolver) resolver).addTool(tool);
    }
}
```

---

## 5.6 常用工具示例
### 天气查询工具
```java
@Component
public class WeatherService {
    
    @Tool(name = "currentWeather", description = "获取当前天气")
    public WeatherInfo getCurrentWeather(
            @ToolParam(description = "城市名") String city,
            @ToolParam(description = "单位：celsius/fahrenheit") String unit) {
        
        // 调用天气 API
        return new WeatherInfo(city, "晴天", 25, unit);
    }
    
    public record WeatherInfo(String city, String condition, int temperature, String unit) {}
}
```

### 数据库查询工具
```java
@Component
public class DatabaseTools {
    
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    @Tool(name = "queryDatabase", description = "执行 SQL 查询")
    public List<Map<String, Object>> query(
            @ToolParam(description = "SQL 查询语句") String sql) {
        return jdbcTemplate.queryForList(sql);
    }
}
```

### 文件操作工具
```java
@Component
public class FileTools {
    
    @Tool(name = "readFile", description = "读取文件内容")
    public String readFile(@ToolParam(description = "文件路径") String path) {
        try {
            return Files.readString(Path.of(path));
        } catch (IOException e) {
            return "Error: " + e.getMessage();
        }
    }
    
    @Tool(name = "writeFile", description = "写入文件")
    public void writeFile(
            @ToolParam(description = "文件路径") String path,
            @ToolParam(description = "文件内容") String content) {
        Files.writeString(Path.of(path), content);
    }
}
```

---

## 5.7 工具调用流程
```plain
用户提问 → AI 分析 → 决定调用工具 → 框架执行工具 → 返回结果 → AI 生成最终回复
```

### 完整示例
```java
@Service
public class ToolCallingService {
    
    @Autowired
    private ChatClient chatClient;
    
    @Autowired
    private WeatherTools weatherTools;
    
    public String askWithTools(String question) {
        return chatClient.prompt()
            .user(question)
            .tools(weatherTools)  // 注册工具
            .call()
            .content();
    }
}

// 使用
String answer = toolCallingService.askWithTools(
    "北京今天适合出门吗？请查一下天气。"
);
// AI 会调用天气工具，然后根据天气信息回答是否适合出门
```

---

## 5.8 工具调用最佳实践
| 实践 | 说明 |
| --- | --- |
| **清晰的描述** | 工具描述要清晰，让 AI 知道何时使用该工具 |
| **参数校验** | 对工具参数进行校验，防止错误输入 |
| **错误处理** | 工具执行失败时返回友好的错误信息 |
| **权限控制** | 敏感操作（如删除）需要额外的权限验证 |
| **超时设置** | 设置合理的超时时间，避免长时间等待 |


---

## 5.9 可观测性
### 启用工具调用日志
```yaml
logging:
  level:
    org.springframework.ai: DEBUG
```

### 工具调用追踪
Spring AI 自动记录工具调用的 span 信息：

+ 工具名称
+ 调用参数
+ 执行结果
+ 执行时间

---

## 5.10 与 MCP 的关系
Spring AI 的 Tool Calling 与 **MCP（Model Context Protocol）** 的关系：

+ **Tool Calling**：Spring AI 内部机制，调用本地定义的 Java 方法
+ **MCP**：标准化协议，允许 AI 调用外部 MCP 服务器提供的工具

MCP 工具可以无缝集成到 Spring AI 的工具调用体系中。

