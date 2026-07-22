package com.ht.demospringai.config;

import com.ht.demospringai.controller.McpController;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MCP Server 配置类
 * 用于注册 MCP 工具和资源配置
 *
 * @author hutao
 * @date 2026-07-21
 */
@Slf4j
@Configuration
public class McpServerConfig {

    /**
     * 注册 MCP Controller 中的所有 @McpTool 方法
     */
    @Bean
    public ToolCallbackProvider mcpTools(McpController mcpController) {
        log.info("正在注册 MCP Tools...");
        return MethodToolCallbackProvider.builder()
                .toolObjects(mcpController)
                .build();
    }
}
