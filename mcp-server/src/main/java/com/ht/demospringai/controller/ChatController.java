package com.ht.demospringai.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@Slf4j
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class ChatController {

    private final ChatClient chatClient;

    /**
     * 普通对话 - 一次性返回完整回复
     */
    @RequestMapping(value = "/chat", produces = "text/html;charset=utf-8")
    public String chat(String query) {
        log.debug("用户说：{}", query);
        return chatClient.prompt()
                .user(query)
                .call().content();
    }

    /**
     * 流式对话 - 逐字返回，适合打字机效果
     * 使用 SSE (Server-Sent Events) 格式输出
     */
    @GetMapping(value = "/chat/stream", produces = "text/event-stream;charset=utf-8")
    public Flux<String> chatStream(@RequestParam String query) {
        log.debug("用户流式提问：{}", query);
        return chatClient.prompt()
                .user(query)
                .stream()
                .content();
    }
}
