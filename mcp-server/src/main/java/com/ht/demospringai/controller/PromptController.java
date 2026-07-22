package com.ht.demospringai.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 提示词工程示例控制器
 *
 * 演示 Spring AI 中各种提示词技术的实际应用，包括：
 * - 提示词模板
 * - 结构化输出
 * - 少样本学习
 * - 链式思考
 * - 角色设定
 * - 多步骤任务分解
 * - 输出格式控制
 */
@Slf4j
@RestController
@RequestMapping("/prompt")
@RequiredArgsConstructor
public class PromptController {

    private final ChatClient chatClient;

    /**
     * 提示词模板
     *
     * 使用占位符动态生成提示词，支持参数替换
     * 示例：/prompt/template?language=Java&count=3
     */
    @GetMapping(value = "/template", produces = "text/html;charset=utf-8")
    public String promptTemplate(
            @RequestParam String language,
            @RequestParam(defaultValue = "3") Integer count) {
        log.debug("提示词模板请求 - 语言: {}, 数量: {}", language, count);

        return chatClient.prompt()
                .user(user -> user
                        .text("请为 {language} 编程语言生成 {count} 个最佳实践建议，每个建议包含标题和详细说明")
                        .param("language", language)
                        .param("count", count.toString()))
                .call()
                .content();
    }

    /**
     * 结构化输出
     *
     * 将 AI 响应自动映射为 Java 对象/JSON 实体
     * 示例：/prompt/structured?actor=Tom Hanks
     */
    @GetMapping("/structured")
    public Map<String, Object> structuredOutput(@RequestParam String actor) {
        log.debug("结构化输出请求 - 演员: {}", actor);

        record ActorFilms(String actor, java.util.List<String> movies) {}

        ActorFilms result = chatClient.prompt()
                .user("请生成演员 " + actor + " 的 5 部代表作电影列表，只返回电影名称")
                .call()
                .entity(ActorFilms.class);

        return Map.of(
                "actor", result.actor(),
                "movies", result.movies()
        );
    }

    /**
     * 少样本学习（Few-Shot Learning）
     *
     * 通过提供示例教会 AI 理解任务模式
     * 示例：/prompt/few-shot?text=这个产品太棒了，完全超出预期
     */
    @GetMapping(value = "/few-shot", produces = "text/html;charset=utf-8")
    public String fewShotLearning(@RequestParam String text) {
        log.debug("少样本学习请求 - 文本: {}", text);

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
                .user(user -> user
                        .text(fewShotPrompt)
                        .param("text", text))
                .call()
                .content();
    }

    /**
     * 链式思考（Chain of Thought）
     *
     * 引导 AI 逐步推理，提高复杂问题解答准确性
     * 示例：/prompt/chain-of-thought?question=一个长方形长10米，宽5米，求面积
     */
    @GetMapping(value = "/chain-of-thought", produces = "text/html;charset=utf-8")
    public String chainOfThought(@RequestParam String question) {
        log.debug("链式思考请求 - 问题: {}", question);

        String cotPrompt = """
                请按照以下步骤解答问题：
                1. 首先识别已知条件
                2. 然后确定适用的公式或方法
                3. 最后计算并给出答案

                问题：{question}

                请逐步思考并回答。
                """;

        return chatClient.prompt()
                .user(user -> user
                        .text(cotPrompt)
                        .param("question", question))
                .call()
                .content();
    }

    /**
     * 角色设定（System Prompt）
     *
     * 使用不同角色设定让 AI 以特定风格回答问题
     * 示例：/prompt/role?role=teacher&content=解释什么是依赖注入
     */
    @GetMapping(value = "/role", produces = "text/html;charset=utf-8")
    public String roleBasedPrompt(
            @RequestParam String role,
            @RequestParam String content) {
        log.debug("角色设定请求 - 角色: {}, 内容: {}", role, content);

        String systemPrompt = switch (role.toLowerCase()) {
            case "teacher" -> "你是一位耐心的老师，用简单易懂的方式解释概念，适合初学者理解。";
            case "expert" -> "你是一位技术专家，提供深入、详细的技术解释，适合有基础的读者。";
            case "poet" -> "你是一位诗人，用优美、富有意境的语言来表达。";
            case "child" -> "你是一个5岁的小朋友，用天真可爱的语言回答问题。";
            default -> "你是一个有帮助的助手。";
        };

        return chatClient.prompt()
                .system(systemPrompt)
                .user(content)
                .call()
                .content();
    }

    /**
     * 多步骤任务分解
     *
     * 将复杂任务分解为多个步骤逐一执行
     * 示例：/prompt/multi-step?topic=Spring Boot
     */
    @GetMapping(value = "/multi-step", produces = "text/html;charset=utf-8")
    public String multiStepTask(@RequestParam String topic) {
        log.debug("多步骤任务请求 - 主题: {}", topic);

        String multiStepPrompt = """
                请针对主题 "{topic}" 完成以下任务：

                步骤1 - 概念解释：
                简要解释这个主题是什么

                步骤2 - 核心要点：
                列出3-5个最重要的知识点

                步骤3 - 实践建议：
                给出2-3个实际应用的建议

                步骤4 - 学习资源：
                推荐相关的学习资料或工具

                请按以上步骤组织回答。
                """;

        return chatClient.prompt()
                .user(user -> user
                        .text(multiStepPrompt)
                        .param("topic", topic))
                .call()
                .content();
    }

    /**
     * 输出格式控制
     *
     * 指定 AI 输出的特定格式（JSON/Markdown/表格等）
     * 示例：/prompt/format?type=json&content=介绍Java的List接口
     */
    @GetMapping(value = "/format", produces = "text/html;charset=utf-8")
    public String formatControl(
            @RequestParam String type,
            @RequestParam String content) {
        log.debug("格式控制请求 - 类型: {}, 内容: {}", type, content);

        String formatInstruction = switch (type.toLowerCase()) {
            case "json" -> "请以 JSON 格式输出，包含 'title', 'description', 'key_points' 字段。";
            case "markdown" -> "请以 Markdown 格式输出，使用适当的标题、列表和代码块。";
            case "table" -> "请以表格形式输出，包含清晰的列标题。";
            case "yaml" -> "请以 YAML 格式输出。";
            default -> "请以清晰的段落形式输出。";
        };

        return chatClient.prompt()
                .user(content + "\n\n" + formatInstruction)
                .call()
                .content();
    }
}
