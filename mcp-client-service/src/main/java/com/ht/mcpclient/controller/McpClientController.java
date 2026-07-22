package com.ht.mcpclient.controller;

import io.modelcontextprotocol.client.McpSyncClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.PostConstruct;
import java.util.*;

/**
 * MCP Client 控制器
 * 演示如何连接 MCP Server 并调用其工具
 *
 * @author hutao
 * @date 2026-07-21
 */
@Slf4j
@RestController
@RequestMapping("/mcp-client")
public class McpClientController {

    private final ChatClient chatClient;
    private final List<McpSyncClient> mcpClients;
    private final ToolCallbackProvider toolCallbackProvider;

    public McpClientController(
            ChatClient.Builder chatClientBuilder,
            List<McpSyncClient> mcpClients,
            ToolCallbackProvider toolCallbackProvider) {
        this.chatClient = chatClientBuilder.build();
        this.mcpClients = mcpClients;
        this.toolCallbackProvider = toolCallbackProvider;
    }

    @PostConstruct
    public void init() {
        log.info("MCP Client 初始化完成，连接到 {} 个 MCP Server", mcpClients.size());
        for (McpSyncClient client : mcpClients) {
            log.info("  - Server: {}", client.getClientInfo());
        }
    }

    // ==================== 基础查询接口 ====================

    /**
     * 使用 MCP 工具回答问题
     * GET /mcp-client/ask?question=北京今天天气怎么样？
     */
    @GetMapping(value = "/ask", produces = "text/html;charset=utf-8")
    public String askWithMcpTools(@RequestParam String question) {
        log.info("MCP Client 收到问题: {}", question);

        // 获取所有 MCP Server 提供的工具
        List<ToolCallback> tools = new ArrayList<>();
        for (ToolCallback tool : toolCallbackProvider.getToolCallbacks()) {
            tools.add(tool);
        }

        log.info("可用 MCP 工具数量: {}", tools.size());

        return chatClient.prompt()
                .system("你是一个智能助手，可以使用各种工具来回答问题。" +
                        "如果用户询问天气，请使用天气工具；" +
                        "如果用户询问产品，请使用产品查询工具；" +
                        "如果用户需要计算，请使用计算器工具。")
                .user(question)
                .tools(tools)
                .call()
                .content();
    }

    /**
     * 发现 MCP Server 上的可用工具
     * GET /mcp-client/discover
     */
    @GetMapping("/discover")
    public Map<String, Object> discoverTools() {
        log.info("发现 MCP Server 上的可用工具");

        List<Map<String, Object>> allTools = new ArrayList<>();

        for (ToolCallback tool : toolCallbackProvider.getToolCallbacks()) {
            Map<String, Object> toolInfo = new HashMap<>();
            toolInfo.put("name", tool.getToolDefinition().name());
            toolInfo.put("description", tool.getToolDefinition().description());
            allTools.add(toolInfo);
        }

        return Map.of(
                "clientName", "mcp-client-demo",
                "connectedServers", mcpClients.size(),
                "totalTools", allTools.size(),
                "tools", allTools
        );
    }

    // ==================== 天气相关接口 ====================

    /**
     * 查询天气（通过 MCP 工具）
     * GET /mcp-client/weather?city=北京
     */
    @GetMapping("/weather")
    public Map<String, Object> queryWeather(@RequestParam String city) {
        log.info("查询天气: {}", city);

        String result = chatClient.prompt()
                .user("查询 " + city + " 的天气情况")
                .tools(toolCallbackProvider.getToolCallbacks())
                .call()
                .content();

        return Map.of(
                "city", city,
                "result", result,
                "timestamp", System.currentTimeMillis()
        );
    }

    /**
     * 获取天气出行建议
     * GET /mcp-client/weather/advice?city=北京
     */
    @GetMapping("/weather/advice")
    public Map<String, Object> getWeatherAdvice(@RequestParam String city) {
        log.info("获取天气出行建议: {}", city);

        String result = chatClient.prompt()
                .user(city + "今天适合出门吗？给出出行建议")
                .tools(toolCallbackProvider.getToolCallbacks())
                .call()
                .content();

        return Map.of(
                "city", city,
                "advice", result,
                "timestamp", System.currentTimeMillis()
        );
    }

    // ==================== 产品相关接口 ====================

    /**
     * 查询产品信息
     * GET /mcp-client/product?id=P001
     */
    @GetMapping("/product")
    public Map<String, Object> queryProduct(@RequestParam String id) {
        log.info("查询产品: {}", id);

        String result = chatClient.prompt()
                .user("查询产品 " + id + " 的详细信息")
                .tools(toolCallbackProvider.getToolCallbacks())
                .call()
                .content();

        return Map.of(
                "productId", id,
                "result", result,
                "timestamp", System.currentTimeMillis()
        );
    }

    /**
     * 按类别搜索产品
     * GET /mcp-client/products?category=手机
     */
    @GetMapping("/products")
    public Map<String, Object> searchProducts(@RequestParam String category) {
        log.info("搜索产品类别: {}", category);

        String result = chatClient.prompt()
                .user("搜索 " + category + " 类别的所有产品")
                .tools(toolCallbackProvider.getToolCallbacks())
                .call()
                .content();

        return Map.of(
                "category", category,
                "result", result,
                "timestamp", System.currentTimeMillis()
        );
    }

    /**
     * 检查库存
     * GET /mcp-client/stock?id=P001&quantity=5
     */
    @GetMapping("/stock")
    public Map<String, Object> checkStock(
            @RequestParam String id,
            @RequestParam int quantity) {
        log.info("检查库存: {}, 数量: {}", id, quantity);

        String result = chatClient.prompt()
                .user("检查产品 " + id + " 的库存，需要购买 " + quantity + " 件")
                .tools(toolCallbackProvider.getToolCallbacks())
                .call()
                .content();

        return Map.of(
                "productId", id,
                "quantity", quantity,
                "result", result,
                "timestamp", System.currentTimeMillis()
        );
    }

    // ==================== 计算相关接口 ====================

    /**
     * 数学计算
     * GET /mcp-client/calculate?expression=15*23+7
     */
    @GetMapping("/calculate")
    public Map<String, Object> calculate(@RequestParam String expression) {
        log.info("计算表达式: {}", expression);

        String result = chatClient.prompt()
                .user("计算: " + expression)
                .tools(toolCallbackProvider.getToolCallbacks())
                .call()
                .content();

        return Map.of(
                "expression", expression,
                "result", result,
                "timestamp", System.currentTimeMillis()
        );
    }

    // ==================== 时间相关接口 ====================

    /**
     * 获取当前时间
     * GET /mcp-client/time
     */
    @GetMapping("/time")
    public Map<String, Object> getCurrentTime() {
        log.info("获取当前时间");

        String result = chatClient.prompt()
                .user("现在几点了？今天星期几？")
                .tools(toolCallbackProvider.getToolCallbacks())
                .call()
                .content();

        return Map.of(
                "result", result,
                "timestamp", System.currentTimeMillis()
        );
    }

    /**
     * 计算距离目标日期天数
     * GET /mcp-client/days-until?date=2027-01-01
     */
    @GetMapping("/days-until")
    public Map<String, Object> daysUntil(@RequestParam String date) {
        log.info("计算距离 {} 还有多少天", date);

        String result = chatClient.prompt()
                .user("距离 " + date + " 还有多少天？")
                .tools(toolCallbackProvider.getToolCallbacks())
                .call()
                .content();

        return Map.of(
                "targetDate", date,
                "result", result,
                "timestamp", System.currentTimeMillis()
        );
    }

    // ==================== 综合场景接口 ====================

    /**
     * 智能助手 - 综合使用多个工具
     * POST /mcp-client/assistant
     * Body: {"question": "iPhone 15 Pro多少钱？买2台需要多少钱？现在几点了？"}
     */
    @PostMapping(value = "/assistant", produces = "text/html;charset=utf-8")
    public String assistant(@RequestBody Map<String, String> request) {
        String question = request.getOrDefault("question", "你好");
        log.info("智能助手收到问题: {}", question);

        return chatClient.prompt()
                .system("你是一个智能助手，可以使用以下工具：\n" +
                        "1. 计算器工具 - 进行数学计算\n" +
                        "2. 天气工具 - 查询天气和出行建议\n" +
                        "3. 产品工具 - 查询产品信息、库存、价格\n" +
                        "4. 时间工具 - 获取当前时间、计算日期\n" +
                        "请根据用户问题选择合适的工具来回答。")
                .user(question)
                .tools(toolCallbackProvider.getToolCallbacks())
                .call()
                .content();
    }

    /**
     * 购物助手
     * POST /mcp-client/shopping
     * Body: {"query": "我想买一部手机，推荐一下"}
     */
    @PostMapping(value = "/shopping", produces = "text/html;charset=utf-8")
    public String shoppingAssistant(@RequestBody Map<String, String> request) {
        String query = request.getOrDefault("query", "你好");
        log.info("购物助手收到查询: {}", query);

        return chatClient.prompt()
                .system("你是一个购物助手，可以：\n" +
                        "1. 查询产品信息和价格\n" +
                        "2. 检查库存\n" +
                        "3. 计算总价\n" +
                        "4. 给出购买建议\n" +
                        "请使用产品工具和计算器工具帮助用户。")
                .user(query)
                .tools(toolCallbackProvider.getToolCallbacks())
                .call()
                .content();
    }

    /**
     * 旅行规划助手
     * POST /mcp-client/travel
     * Body: {"destination": "北京", "days": 3}
     */
    @PostMapping(value = "/travel", produces = "text/html;charset=utf-8")
    public String travelPlanner(@RequestBody Map<String, Object> request) {
        String destination = (String) request.getOrDefault("destination", "北京");
        int days = (int) request.getOrDefault("days", 3);

        log.info("旅行规划: {}, {}天", destination, days);

        return chatClient.prompt()
                .system("你是一个旅行规划助手，可以：\n" +
                        "1. 查询目的地天气\n" +
                        "2. 给出出行建议\n" +
                        "3. 计算行程天数\n" +
                        "请使用天气工具和时间工具帮助用户规划旅行。")
                .user("帮我规划一个去" + destination + "的" + days + "天旅行")
                .tools(toolCallbackProvider.getToolCallbacks())
                .call()
                .content();
    }

    // ==================== 状态监控接口 ====================

    /**
     * MCP Client 状态
     * GET /mcp-client/status
     */
    @GetMapping("/status")
    public Map<String, Object> getStatus() {
        List<Map<String, Object>> connections = new ArrayList<>();

        for (McpSyncClient client : mcpClients) {
            Map<String, Object> conn = new HashMap<>();
            conn.put("clientInfo", client.getClientInfo());
            conn.put("serverInfo", client.getServerInfo());
            connections.add(conn);
        }

        return Map.of(
                "clientName", "mcp-client-demo",
                "clientVersion", "1.0.0",
                "activeConnections", mcpClients.size(),
                "availableTools", toolCallbackProvider.getToolCallbacks().length,
                "connections", connections,
                "timestamp", System.currentTimeMillis()
        );
    }
}
