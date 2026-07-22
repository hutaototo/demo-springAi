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
     * 普通对话聊天功能的模型
     * @param model 用百炼的qwen-max模型，需要在yaml中做必要配置
     */
    @Bean
    public ChatClient chatClient(OpenAiChatModel model) {
        log.debug("初始化ChatClient...");
        // 简单创建实例
        return ChatClient.create(model);

        //// 或使用builder创建更高级控制
        //return ChatClient
        //        .builder(model) // 也可以使用ChatClient.Builder，利用build获取ChatClient对象
        //        .defaultSystem("你是一个专业的乌龟养殖专家，帮助用户解决问题。")
        //        .build();
    }
}