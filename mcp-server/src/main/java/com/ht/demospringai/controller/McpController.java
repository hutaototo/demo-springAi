package com.ht.demospringai.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * MCP (Model Context Protocol) 示例控制器
 * 演示如何使用 @McpTool、@McpResource 等注解创建 MCP 工具
 *
 * @author hutao
 * @date 2026-07-21
 */
@Slf4j
@RestController
@RequestMapping("/mcp")
public class McpController {

    private final ObjectProvider<ChatClient.Builder> chatClientBuilderProvider;
    private ChatClient chatClient;

    // 模拟数据库
    private static final Map<String, Product> PRODUCT_DB = new HashMap<>();
    private static final Map<String, String> CONFIG_DB = new HashMap<>();
    private static final Map<String, WeatherInfo> WEATHER_DB = new HashMap<>();

    static {
        // 初始化产品数据
        PRODUCT_DB.put("P001", new Product("P001", "iPhone 15 Pro", "手机", 8999.00, 100));
        PRODUCT_DB.put("P002", new Product("P002", "MacBook Pro 14", "笔记本", 14999.00, 50));
        PRODUCT_DB.put("P003", new Product("P003", "AirPods Pro 2", "耳机", 1899.00, 200));
        PRODUCT_DB.put("P004", new Product("P004", "iPad Air", "平板", 4799.00, 80));
        PRODUCT_DB.put("P005", new Product("P005", "Apple Watch S9", "手表", 2999.00, 150));

        // 初始化配置数据
        CONFIG_DB.put("app.name", "SpringAI Demo");
        CONFIG_DB.put("app.version", "1.0.0");
        CONFIG_DB.put("app.author", "hutao");
        CONFIG_DB.put("ai.model", "gpt-4");
        CONFIG_DB.put("ai.temperature", "0.7");

        // 初始化天气数据
        WEATHER_DB.put("北京", new WeatherInfo("北京", "晴天", 28, "25%", "3级", "适宜出行"));
        WEATHER_DB.put("上海", new WeatherInfo("上海", "多云", 26, "60%", "2级", "适宜出行"));
        WEATHER_DB.put("广州", new WeatherInfo("广州", "小雨", 30, "85%", "4级", "记得带伞"));
        WEATHER_DB.put("深圳", new WeatherInfo("深圳", "雷阵雨", 29, "80%", "5级", "减少外出"));
        WEATHER_DB.put("杭州", new WeatherInfo("杭州", "阴天", 24, "70%", "2级", "适宜出行"));
        WEATHER_DB.put("成都", new WeatherInfo("成都", "多云", 22, "65%", "1级", "适宜出行"));
    }

    public McpController(ObjectProvider<ChatClient.Builder> chatClientBuilderProvider) {
        this.chatClientBuilderProvider = chatClientBuilderProvider;
    }

    private ChatClient getChatClient() {
        if (this.chatClient == null) {
            this.chatClient = chatClientBuilderProvider.getIfAvailable().build();
        }
        return this.chatClient;
    }

    // ==================== MCP Tool 示例 ====================

    /**
     * MCP Tool 示例1：计算器
     * 使用 @McpTool 注解定义 MCP 工具
     */
    @Tool(name = "calculator_add", description = "将两个数字相加")
    public double add(
            @ToolParam(description = "第一个数字", required = true) double a,
            @ToolParam(description = "第二个数字", required = true) double b) {
        log.info("MCP Tool [calculator_add] 被调用: {} + {}", a, b);
        return a + b;
    }

    @Tool(name = "calculator_multiply", description = "将两个数字相乘")
    public double multiply(
            @ToolParam(description = "第一个数字", required = true) double a,
            @ToolParam(description = "第二个数字", required = true) double b) {
        log.info("MCP Tool [calculator_multiply] 被调用: {} * {}", a, b);
        return a * b;
    }

    @Tool(name = "calculator_divide", description = "将两个数字相除")
    public double divide(
            @ToolParam(description = "被除数", required = true) double a,
            @ToolParam(description = "除数", required = true) double b) {
        log.info("MCP Tool [calculator_divide] 被调用: {} / {}", a, b);
        if (b == 0) {
            throw new IllegalArgumentException("除数不能为0");
        }
        return a / b;
    }

    // ==================== MCP Tool 示例：天气查询 ====================

    @Tool(name = "get_weather", description = "获取指定城市的当前天气信息")
    public WeatherInfo getWeather(
            @ToolParam(description = "城市名称，如: 北京、上海、广州", required = true) String city) {
        log.info("MCP Tool [get_weather] 被调用: city={}", city);

        WeatherInfo info = WEATHER_DB.get(city);
        if (info == null) {
            // 随机生成天气数据
            String[] conditions = {"晴天", "多云", "阴天", "小雨"};
            Random random = new Random();
            info = new WeatherInfo(
                    city,
                    conditions[random.nextInt(conditions.length)],
                    20 + random.nextInt(15),
                    (30 + random.nextInt(60)) + "%",
                    (random.nextInt(5) + 1) + "级",
                    "天气信息仅供参考"
            );
        }
        return info;
    }

    @Tool(name = "get_weather_advice", description = "根据天气获取出行建议")
    public String getWeatherAdvice(
            @ToolParam(description = "城市名称", required = true) String city) {
        log.info("MCP Tool [get_weather_advice] 被调用: city={}", city);

        WeatherInfo weather = getWeather(city);
        return String.format("%s今天%s，气温%d°C，%s，%s",
                city, weather.condition(), weather.temperature(),
                weather.windLevel(), weather.advice());
    }

    // ==================== MCP Tool 示例：产品查询 ====================

    @Tool(name = "get_product_by_id", description = "根据产品ID查询产品详细信息")
    public Product getProductById(
            @ToolParam(description = "产品ID，如: P001", required = true) String productId) {
        log.info("MCP Tool [get_product_by_id] 被调用: productId={}", productId);

        Product product = PRODUCT_DB.get(productId);
        if (product == null) {
            return new Product(productId, "未知产品", "未知类别", 0.0, 0);
        }
        return product;
    }

    @Tool(name = "search_products_by_category", description = "按类别搜索产品")
    public List<Product> searchProductsByCategory(
            @ToolParam(description = "产品类别，如: 手机、笔记本、耳机", required = true) String category) {
        log.info("MCP Tool [search_products_by_category] 被调用: category={}", category);

        List<Product> results = new ArrayList<>();
        for (Product p : PRODUCT_DB.values()) {
            if (p.category().equalsIgnoreCase(category)) {
                results.add(p);
            }
        }
        return results;
    }

    @Tool(name = "get_all_products", description = "获取所有产品列表")
    public List<Product> getAllProducts() {
        log.info("MCP Tool [get_all_products] 被调用");
        return new ArrayList<>(PRODUCT_DB.values());
    }

    @Tool(name = "check_stock", description = "检查产品库存")
    public String checkStock(
            @ToolParam(description = "产品ID", required = true) String productId,
            @ToolParam(description = "需要数量", required = true) int quantity) {
        log.info("MCP Tool [check_stock] 被调用: productId={}, quantity={}", productId, quantity);

        Product product = PRODUCT_DB.get(productId);
        if (product == null) {
            return "产品不存在";
        }

        if (product.stock() >= quantity) {
            return String.format("产品 %s 库存充足，当前库存: %d，可购买 %d 件",
                    product.name(), product.stock(), quantity);
        } else {
            return String.format("产品 %s 库存不足，当前库存: %d，需要 %d 件",
                    product.name(), product.stock(), quantity);
        }
    }

    // ==================== MCP Tool 示例：时间日期 ====================

    @Tool(name = "get_current_time", description = "获取当前日期和时间")
    public String getCurrentTime() {
        log.info("MCP Tool [get_current_time] 被调用");
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    @Tool(name = "get_current_date", description = "获取当前日期")
    public String getCurrentDate() {
        log.info("MCP Tool [get_current_date] 被调用");
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }

    @Tool(name = "get_day_of_week", description = "获取今天是星期几")
    public String getDayOfWeek() {
        log.info("MCP Tool [get_day_of_week] 被调用");
        String[] days = {"星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"};
        return days[LocalDateTime.now().getDayOfWeek().getValue() % 7];
    }

    @Tool(name = "days_until", description = "计算距离指定日期还有多少天")
    public long daysUntil(
            @ToolParam(description = "目标日期，格式: yyyy-MM-dd", required = true) String targetDate) {
        log.info("MCP Tool [days_until] 被调用: targetDate={}", targetDate);
        try {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime target = LocalDateTime.parse(targetDate + "T00:00:00");
            return java.time.Duration.between(now, target).toDays();
        } catch (Exception e) {
            return -1;
        }
    }

    // ==================== MCP Resource 示例 ====================

    @McpResource(uri = "config://{key}", name = "Application Configuration", description = "获取应用配置信息")
    public String getConfig(String key) {
        log.info("MCP Resource [config://{}] 被访问", key);
        return CONFIG_DB.getOrDefault(key, "配置项不存在");
    }

    @McpResource(uri = "product://{id}", name = "Product Resource", description = "通过URI访问产品资源")
    public String getProductResource(String id) {
        log.info("MCP Resource [product://{}] 被访问", id);
        Product product = PRODUCT_DB.getOrDefault(id, new Product(id, "未知产品", "未知", 0.0, 0));
        return String.format("{\"id\":\"%s\",\"name\":\"%s\",\"category\":\"%s\",\"price\":%.2f,\"stock\":%d}",
                product.id(), product.name(), product.category(), product.price(), product.stock());
    }

    // ==================== HTTP API 端点（用于测试）====================

    /**
     * 测试端点：直接调用 MCP Tool
     */
    @GetMapping("/test/calculator/add")
    public Map<String, Object> testCalculatorAdd(
            @RequestParam double a,
            @RequestParam double b) {
        double result = add(a, b);
        return Map.of(
                "operation", "add",
                "a", a,
                "b", b,
                "result", result
        );
    }

    @GetMapping("/test/weather/{city}")
    public WeatherInfo testWeather(@PathVariable String city) {
        return getWeather(city);
    }

    @GetMapping("/test/product/{id}")
    public Product testProduct(@PathVariable String id) {
        return getProductById(id);
    }

    @GetMapping("/test/products")
    public List<Product> testAllProducts() {
        return getAllProducts();
    }

    @GetMapping("/test/time")
    public Map<String, String> testTime() {
        return Map.of(
                "currentTime", getCurrentTime(),
                "currentDate", getCurrentDate(),
                "dayOfWeek", getDayOfWeek()
        );
    }

    /**
     * 列出所有可用的 MCP Tools
     */
    @GetMapping("/tools")
    public Map<String, Object> listTools() {
        List<Map<String, String>> tools = new ArrayList<>();

        tools.add(Map.of("name", "calculator_add", "description", "将两个数字相加"));
        tools.add(Map.of("name", "calculator_multiply", "description", "将两个数字相乘"));
        tools.add(Map.of("name", "calculator_divide", "description", "将两个数字相除"));
        tools.add(Map.of("name", "get_weather", "description", "获取指定城市的当前天气信息"));
        tools.add(Map.of("name", "get_weather_advice", "description", "根据天气获取出行建议"));
        tools.add(Map.of("name", "get_product_by_id", "description", "根据产品ID查询产品详细信息"));
        tools.add(Map.of("name", "search_products_by_category", "description", "按类别搜索产品"));
        tools.add(Map.of("name", "get_all_products", "description", "获取所有产品列表"));
        tools.add(Map.of("name", "check_stock", "description", "检查产品库存"));
        tools.add(Map.of("name", "get_current_time", "description", "获取当前日期和时间"));
        tools.add(Map.of("name", "get_current_date", "description", "获取当前日期"));
        tools.add(Map.of("name", "get_day_of_week", "description", "获取今天是星期几"));
        tools.add(Map.of("name", "days_until", "description", "计算距离指定日期还有多少天"));

        return Map.of(
                "totalTools", tools.size(),
                "tools", tools
        );
    }

    /**
     * 列出所有可用的 MCP Resources
     */
    @GetMapping("/resources")
    public Map<String, Object> listResources() {
        List<Map<String, String>> resources = new ArrayList<>();

        resources.add(Map.of("uri", "config://{key}", "name", "Application Configuration"));
        resources.add(Map.of("uri", "product://{id}", "name", "Product Resource"));

        return Map.of(
                "totalResources", resources.size(),
                "resources", resources
        );
    }

    // ==================== 数据模型 ====================

    public record Product(
            String id,
            String name,
            String category,
            double price,
            int stock
    ) {}

    public record WeatherInfo(
            String city,
            String condition,
            int temperature,
            String humidity,
            String windLevel,
            String advice
    ) {}
}
