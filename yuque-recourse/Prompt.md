# Prompt 提示词官方文档总结
> **原文链接**: [https://springdoc.cn/spring-ai/api/prompt.html](https://springdoc.cn/spring-ai/api/prompt.html)
>

## 2.1 Prompt 核心概念
Prompt（提示词）是指导 AI 模型生成输出的**输入文本**，包含：

+ **上下文（Context）** - 为模型提供背景信息
+ **指令（Instructions）** - 告诉模型执行什么任务
+ **输入数据（Input Data）** - 需要处理的具体内容
+ **输出指示（Output Indicator）** - 期望的输出格式

### 消息类型
| 消息类型 | 说明 | 示例 |
| --- | --- | --- |
| **System Message** | 设定 AI 角色和行为准则 | "你是一个专业的代码审查助手" |
| **User Message** | 用户的实际输入/问题 | "请检查这段代码是否有 bug" |
| **Assistant Message** | AI 的回复内容 | 模型的生成结果 |
| **Function Message** | 工具/函数调用结果 | 外部 API 返回数据 |


---

## 2.2 Prompt 创建方式
### 方式一：使用 Prompt 类直接创建
```java
// 简单创建
Prompt prompt = new Prompt("你好，请介绍一下 Spring Boot");

// 带消息列表创建
Message systemMessage = new SystemMessage("你是一个 Java 专家");
Message userMessage = new UserMessage("什么是依赖注入？");
Prompt prompt = new Prompt(List.of(systemMessage, userMessage));
```

### 方式二：使用 ChatClient 流式 API（推荐）
```java
String response = chatClient.prompt()
    .system("你是一个专业的技术文档撰写者")
    .user("请解释 REST API 设计原则")
    .call()
    .content();
```

---

## 2.3 提示词模板（Prompt Templates）
使用占位符实现动态内容替换：

```java
String template = "请为 {language} 编程语言生成 {count} 个学习建议";

String response = chatClient.prompt()
    .user(u -> u
        .text(template)
        .param("language", "Java")
        .param("count", "5"))
    .call()
    .content();
```

### 模板渲染器
默认使用 **StringTemplate** 引擎，支持自定义分隔符：

```java
// 使用 <> 作为分隔符（避免 JSON 冲突）
String response = chatClient.prompt()
    .user(u -> u
        .text("处理以下 JSON: <json>")
        .param("json", jsonData))
    .templateRenderer(StTemplateRenderer.builder()
        .startDelimiterToken('<')
        .endDelimiterToken('>')
        .build())
    .call()
    .content();
```

---

## 2.4 提示词工程技术
### 链式思考（Chain of Thought）
引导 AI 逐步推理：

```plain
问题：一个长方形长 10 米，宽 5 米，求面积。

请按以下步骤解答：
1. 首先识别已知条件
2. 然后确定适用的公式
3. 最后计算并给出答案
```

### 少样本学习（Few-Shot Learning）
通过示例教 AI 理解任务：

```plain
将以下中文翻译成英文：

示例1：
中文：你好
英文：Hello

示例2：
中文：谢谢
英文：Thank you

现在翻译：
中文：早上好
英文：
```

### ReAct（推理+行动）
结合推理和工具调用：

```plain
问题：2024 年诺贝尔文学奖得主是谁？

思考：我需要搜索最新的获奖信息
行动：调用搜索工具查询 "2024 诺贝尔文学奖"
观察：搜索结果显示得主是...
最终答案：...
```

---

## 2.5 Token 概念
Token 是 AI 模型处理文本的**基本单位**：

+ **换算关系**：1 Token ≈ 0.75 个英文单词
+ **计费依据**：按输入 + 输出的总 Token 数计费
+ **上下文窗口**：模型单次能处理的最大 Token 数（如 GPT-3 4K，Claude 100K）

### Token 使用优化建议
1. **精简提示词**：去除冗余内容，降低 Token 消耗
2. **控制输出长度**：通过指令限制响应长度
3. **避免无关上下文**：只发送必要的信息

```java
// 获取 Token 使用信息
ChatResponse response = chatClient.prompt()
    .user("你好")
    .call()
    .chatResponse();

// 查看 Token 使用情况
int promptTokens = response.getMetadata().getUsage().getPromptTokens();
int generationTokens = response.getMetadata().getUsage().getGenerationTokens();
int totalTokens = response.getMetadata().getUsage().getTotalTokens();
```

---

## 2.6 提示词最佳实践
| 实践 | 说明 |
| --- | --- |
| **明确具体** | 清晰描述任务要求，避免模糊表述 |
| **提供上下文** | 给足背景信息，帮助 AI 理解场景 |
| **指定格式** | 要求特定输出格式（JSON、Markdown 等） |
| **使用分隔符** | 用 ```、""" 等区分不同内容块 |
| **设定边界** | 明确告诉 AI 不应该做什么 |
| **迭代优化** | 根据结果不断调整提示词 |


### 示例：结构化提示词
```plain
【角色】
你是一个专业的数据分析师

【任务】
分析以下销售数据并给出建议

【数据】
{sales_data}

【输出要求】
1. 以 JSON 格式输出
2. 包含趋势分析、问题诊断、改进建议三个字段
3. 使用中文回复
```

---

# 
