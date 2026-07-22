package com.ht.demospringai.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 聊天记忆功能示例控制器
 * 演示 Spring AI 中 Chat Memory 的各种使用方式
 */
@Slf4j
@RestController
@RequestMapping("/memory")
@RequiredArgsConstructor
public class ChatMemoryController {

    private final ChatClient chatClient;

    // 内存存储的会话记忆（演示用，生产环境应使用数据库存储）
    private final Map<String, ChatMemory> sessionMemories = new ConcurrentHashMap<>();

    /**
     * 1. 基础对话记忆 - 使用 Advisor 自动管理
     * 示例：
     * POST /memory/chat?sessionId=123
     * Body: { "message": "你好，我叫张三" }
     */
    @PostMapping("/chat")
    public Map<String, Object> chatWithMemory(
            @RequestParam String sessionId,
            @RequestBody ChatRequest request) {
        log.debug("对话请求 - 会话ID: {}, 消息: {}", sessionId, request.message());

        // 获取或创建该会话的记忆
        ChatMemory chatMemory = sessionMemories.computeIfAbsent(sessionId, k -> {
            return MessageWindowChatMemory.builder()
                    .chatMemoryRepository(new InMemoryChatMemoryRepository())
                    .maxMessages(10)  // 保留最近10条消息
                    .build();
        });

        // 使用 Advisor 自动管理记忆
        // 通过 advisors() 方法设置 conversationId 参数
        String response = chatClient.prompt()
                .advisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .advisors(advisor -> advisor.param("chat_memory_conversation_id", sessionId))
                .user(request.message())
                .call()
                .content();

        // 获取当前会话的历史记录
        List<Message> history = chatMemory.get(sessionId);

        return Map.of(
                "sessionId", sessionId,
                "response", response,
                "historySize", history.size()
        );
    }

    /**
     * 2. 获取会话历史记录
     * 示例：GET /memory/history?sessionId=123
     */
    @GetMapping("/history")
    public Map<String, Object> getSessionHistory(@RequestParam String sessionId) {
        log.debug("获取历史记录 - 会话ID: {}", sessionId);

        ChatMemory chatMemory = sessionMemories.get(sessionId);
        if (chatMemory == null) {
            return Map.of(
                    "sessionId", sessionId,
                    "messages", List.of(),
                    "message", "会话不存在或已过期"
            );
        }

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

    /**
     * 3. 清除会话记忆
     * 示例：DELETE /memory/clear?sessionId=123
     */
    @DeleteMapping("/clear")
    public Map<String, Object> clearSessionMemory(@RequestParam String sessionId) {
        log.debug("清除会话记忆 - 会话ID: {}", sessionId);

        ChatMemory chatMemory = sessionMemories.get(sessionId);
        if (chatMemory != null) {
            chatMemory.clear(sessionId);
            sessionMemories.remove(sessionId);
            return Map.of(
                    "sessionId", sessionId,
                    "status", "success",
                    "message", "会话记忆已清除"
            );
        }

        return Map.of(
                "sessionId", sessionId,
                "status", "not_found",
                "message", "会话不存在"
        );
    }

    /**
     * 4. 创建新会话
     * 示例：POST /memory/session
     */
    @PostMapping("/session")
    public Map<String, Object> createSession() {
        String sessionId = UUID.randomUUID().toString().substring(0, 8);
        log.debug("创建新会话 - 会话ID: {}", sessionId);

        // 预创建记忆存储
        ChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(20)
                .build();

        sessionMemories.put(sessionId, chatMemory);

        return Map.of(
                "sessionId", sessionId,
                "status", "created",
                "message", "新会话已创建，请使用此 sessionId 进行对话"
        );
    }

    /**
     * 5. 多轮对话测试 - 验证记忆功能
     * 示例：
     * 第1轮 POST /memory/test-round?sessionId=test001&message=我叫李四
     * 第2轮 POST /memory/test-round?sessionId=test001&message=我叫什么名字？
     */
    @PostMapping("/test-round")
    public Map<String, Object> testMultiRoundConversation(
            @RequestParam String sessionId,
            @RequestParam String message) {
        log.debug("多轮对话测试 - 会话ID: {}, 消息: {}", sessionId, message);

        ChatMemory chatMemory = sessionMemories.computeIfAbsent(sessionId, k -> {
            return MessageWindowChatMemory.builder()
                    .chatMemoryRepository(new InMemoryChatMemoryRepository())
                    .maxMessages(10)
                    .build();
        });

        String response = chatClient.prompt()
                .advisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .advisors(advisor -> advisor.param("chat_memory_conversation_id", sessionId))
                .user(message)
                .call()
                .content();

        // 获取当前历史
        List<Message> history = chatMemory.get(sessionId);

        return Map.of(
                "sessionId", sessionId,
                "round", history.size() / 2 + 1,  // 轮次 = 消息数 / 2（一问一答）
                "yourMessage", message,
                "aiResponse", response,
                "totalMessages", history.size()
        );
    }

    /**
     * 6. 带系统提示词的对话记忆
     * 示例：
     * POST /memory/chat-with-system?sessionId=456
     * Body: { "message": "你好" }
     */
    @PostMapping("/chat-with-system")
    public Map<String, Object> chatWithSystemPrompt(
            @RequestParam String sessionId,
            @RequestBody ChatRequest request) {
        log.debug("带系统提示词的对话 - 会话ID: {}", sessionId);

        ChatMemory chatMemory = sessionMemories.computeIfAbsent(sessionId, k -> {
            return MessageWindowChatMemory.builder()
                    .chatMemoryRepository(new InMemoryChatMemoryRepository())
                    .maxMessages(10)
                    .build();
        });

        String response = chatClient.prompt()
                .system("你是一位专业的 Java 技术专家，擅长解答编程相关问题。" +
                        "回答要简洁明了，适合初学者理解。")
                .advisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .advisors(advisor -> advisor.param("chat_memory_conversation_id", sessionId))
                .user(request.message())
                .call()
                .content();

        return Map.of(
                "sessionId", sessionId,
                "response", response,
                "systemPrompt", "已设置（Java 技术专家）"
        );
    }

    /**
     * 7. 获取所有活跃会话
     * 示例：GET /memory/sessions
     */
    @GetMapping("/sessions")
    public Map<String, Object> getAllSessions() {
        log.debug("获取所有活跃会话");

        Map<String, Object> sessions = new HashMap<>();
        sessionMemories.forEach((sessionId, memory) -> {
            List<Message> messages = memory.get(sessionId);
            sessions.put(sessionId, Map.of(
                    "messageCount", messages.size(),
                    "active", !messages.isEmpty()
            ));
        });

        return Map.of(
                "totalSessions", sessionMemories.size(),
                "sessions", sessions
        );
    }

    /**
     * 8. 模拟角色扮演对话（带记忆）
     * 示例：
     * POST /memory/role-play?sessionId=rpg001&role=wizard
     * Body: { "message": "你是谁？" }
     */
    @PostMapping("/role-play")
    public Map<String, Object> rolePlayWithMemory(
            @RequestParam String sessionId,
            @RequestParam String role,
            @RequestBody ChatRequest request) {
        log.debug("角色扮演对话 - 会话ID: {}, 角色: {}", sessionId, role);

        String rolePrompt = switch (role.toLowerCase()) {
            case "wizard" -> "你是一位睿智的魔法师，说话带有神秘感，经常引用古老的咒语。";
            case "pirate" -> "你是一位海盗船长，说话带有海盗口音，喜欢说'Arrr!'和谈论宝藏。";
            case "robot" -> "你是一台先进的人工智能机器人，说话机械但友好，经常使用技术术语。";
            default -> "你是一个有帮助的助手。";
        };

        ChatMemory chatMemory = sessionMemories.computeIfAbsent(sessionId, k -> {
            return MessageWindowChatMemory.builder()
                    .chatMemoryRepository(new InMemoryChatMemoryRepository())
                    .maxMessages(15)
                    .build();
        });

        String response = chatClient.prompt()
                .system(rolePrompt + "请记住用户的名字和偏好，在后续对话中保持角色一致性。")
                .advisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .advisors(advisor -> advisor.param("chat_memory_conversation_id", sessionId))
                .user(request.message())
                .call()
                .content();

        return Map.of(
                "sessionId", sessionId,
                "role", role,
                "response", response,
                "roleDescription", rolePrompt.substring(0, Math.min(50, rolePrompt.length())) + "..."
        );
    }

    // ==================== 内部记录类定义 ====================

    public record ChatRequest(String message) {}
}
