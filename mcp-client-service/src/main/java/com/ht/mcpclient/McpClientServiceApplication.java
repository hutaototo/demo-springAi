package com.ht.mcpclient;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * MCP Client 服务启动类
 *
 * @author hutao
 * @date 2026-07-21
 */
@Slf4j
@SpringBootApplication
public class McpClientServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(McpClientServiceApplication.class, args);
        log.info("========================================");
        log.info("MCP Client Service 启动成功!");
        log.info("端口: 8081");
        log.info("========================================");
    }
}
