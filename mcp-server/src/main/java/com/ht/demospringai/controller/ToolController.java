package com.ht.demospringai.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 工具调用示例控制器
 * 演示 Spring AI 的 Tool Calling 功能
 *
 * @author hutao
 * @date 2026-07-21
 */
@Slf4j
@RestController
@RequestMapping("/tools")
@RequiredArgsConstructor
public class ToolController {

    private final ChatClient chatClient;
    // ==================== 基础工具调用示例 ====================

    /**
     * 示例1：使用计算工具
     * GET /tools/calculate?expression=15*23+7
     */
    @GetMapping(value = "/calculate", produces = "text/html;charset=utf-8")
    public String calculate(@RequestParam String expression) {
        log.info("计算表达式: {}", expression);

        return chatClient.prompt()
                .user("请计算: " + expression)
                .tools(new CalculatorTool())
                .call()
                .content();
    }

    /**
     * 计算工具类
     */
    public static class CalculatorTool {

        @Tool(name = "calculate", description = "执行数学计算表达式")
        public double calculate(
                @ToolParam(description = "数学表达式，如: 15*23+7") String expression) {
            log.info("执行计算: {}", expression);

            // 简单的表达式计算（实际项目中可使用更安全的计算库）
            try {
                return evaluateExpression(expression);
            } catch (Exception e) {
                log.error("计算错误", e);
                return Double.NaN;
            }
        }

        private double evaluateExpression(String expr) {
            // 移除空格
            expr = expr.replaceAll("\\s+", "");

            // 处理括号
            while (expr.contains("(")) {
                int start = expr.lastIndexOf("(");
                int end = expr.indexOf(")", start);
                if (end == -1) throw new IllegalArgumentException("括号不匹配");

                String inner = expr.substring(start + 1, end);
                double result = evaluateSimple(inner);
                expr = expr.substring(0, start) + result + expr.substring(end + 1);
            }

            return evaluateSimple(expr);
        }

        private double evaluateSimple(String expr) {
            // 处理乘除
            String[] multiplyDivide = expr.split("(?=[+\\-])|(?<=[+\\-])");
            double result = 0;
            char lastOp = '+';

            for (String part : multiplyDivide) {
                if (part.isEmpty()) continue;

                if (part.equals("+")) {
                    lastOp = '+';
                } else if (part.equals("-")) {
                    lastOp = '-';
                } else {
                    double value = parseMultiplyDivide(part);
                    if (lastOp == '+') {
                        result += value;
                    } else {
                        result -= value;
                    }
                }
            }

            return result;
        }

        private double parseMultiplyDivide(String expr) {
            String[] parts = expr.split("(?=[*/])|(?<=[*/])");
            double result = 1;
            char lastOp = '*';

            for (String part : parts) {
                if (part.isEmpty()) continue;

                if (part.equals("*")) {
                    lastOp = '*';
                } else if (part.equals("/")) {
                    lastOp = '/';
                } else {
                    double value = Double.parseDouble(part);
                    if (lastOp == '*') {
                        result *= value;
                    } else {
                        result /= value;
                    }
                }
            }

            return result;
        }
    }

    // ==================== 天气查询工具示例 ====================

    /**
     * 示例2：天气查询
     * GET /tools/weather?city=北京
     */
    @GetMapping(value = "/weather", produces = "text/html;charset=utf-8")
    public String weatherQuery(@RequestParam String city) {
        log.info("查询天气: {}", city);

        return chatClient.prompt()
                .user("查询 " + city + " 的天气情况，并给出出行建议")
                .tools(new WeatherTool())
                .call()
                .content();
    }

    /**
     * 天气工具类
     */
    public static class WeatherTool {

        // 模拟天气数据
        private static final Map<String, WeatherInfo> WEATHER_DB = new HashMap<>();

        static {
            WEATHER_DB.put("北京", new WeatherInfo("北京", "晴天", 28, "25%", "3级"));
            WEATHER_DB.put("上海", new WeatherInfo("上海", "多云", 26, "60%", "2级"));
            WEATHER_DB.put("广州", new WeatherInfo("广州", "小雨", 30, "85%", "4级"));
            WEATHER_DB.put("深圳", new WeatherInfo("深圳", "雷阵雨", 29, "80%", "5级"));
            WEATHER_DB.put("杭州", new WeatherInfo("杭州", "阴天", 24, "70%", "2级"));
            WEATHER_DB.put("成都", new WeatherInfo("成都", "多云", 22, "65%", "1级"));
        }

        @Tool(name = "getWeather", description = "获取指定城市的当前天气信息")
        public WeatherInfo getWeather(
                @ToolParam(description = "城市名称，如: 北京、上海、广州") String city) {
            log.info("获取天气: {}", city);

            WeatherInfo info = WEATHER_DB.get(city);
            if (info == null) {
                // 随机生成天气数据
                String[] conditions = {"晴天", "多云", "阴天", "小雨", "雷阵雨"};
                Random random = new Random();
                info = new WeatherInfo(
                        city,
                        conditions[random.nextInt(conditions.length)],
                        20 + random.nextInt(15),
                        (30 + random.nextInt(60)) + "%",
                        (random.nextInt(5) + 1) + "级"
                );
            }
            return info;
        }

        public record WeatherInfo(
                String city,
                String condition,
                int temperature,
                String humidity,
                String windLevel
        ) {}
    }

    // ==================== 日期时间工具示例 ====================

    /**
     * 示例3：日期时间查询
     * GET /tools/datetime
     */
    @GetMapping(value = "/datetime", produces = "text/html;charset=utf-8")
    public String dateTimeQuery() {
        return chatClient.prompt()
                .user("现在几点了？今天星期几？距离2027年春节还有多少天？")
                .tools(new DateTimeTool())
                .call()
                .content();
    }

    /**
     * 日期时间工具类
     */
    public static class DateTimeTool {

        @Tool(name = "getCurrentTime", description = "获取当前日期和时间")
        public String getCurrentTime() {
            LocalDateTime now = LocalDateTime.now();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss EEEE");
            return now.format(formatter);
        }

        @Tool(name = "getCurrentDate", description = "获取当前日期")
        public String getCurrentDate() {
            return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        }

        @Tool(name = "daysUntil", description = "计算距离指定日期还有多少天")
        public long daysUntil(
                @ToolParam(description = "目标日期，格式: yyyy-MM-dd") String targetDate) {
            try {
                LocalDateTime now = LocalDateTime.now();
                LocalDateTime target = LocalDateTime.parse(targetDate + "T00:00:00");
                return java.time.Duration.between(now, target).toDays();
            } catch (Exception e) {
                return -1;
            }
        }

        @Tool(name = "getDayOfWeek", description = "获取今天是星期几")
        public String getDayOfWeek() {
            String[] days = {"星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"};
            return days[LocalDateTime.now().getDayOfWeek().getValue() % 7];
        }
    }

    // ==================== 综合工具调用示例 ====================

    /**
     * 示例4：多工具组合使用
     * POST /tools/assistant
     * Body: {"question": "北京今天天气怎么样？适合出门吗？现在几点了？"}
     */
    @PostMapping(value = "/assistant", produces = "text/html;charset=utf-8")
    public String assistant(@RequestBody Map<String, String> request) {
        String question = request.getOrDefault("question", "你好");
        log.info("智能助手收到问题: {}", question);

        return chatClient.prompt()
                .system("你是一个智能助手，可以查询天气、计算数学问题、获取时间等。请根据用户需求调用合适的工具。")
                .user(question)
                .tools(new WeatherTool(), new CalculatorTool(), new DateTimeTool())
                .call()
                .content();
    }

    // ==================== 数据库查询工具示例 ====================

    /**
     * 示例5：模拟数据库查询
     * GET /tools/product?productId=P001
     */
    @GetMapping(value = "/product", produces = "text/html;charset=utf-8")
    public String productQuery(@RequestParam String productId) {
        return chatClient.prompt()
                .user("查询产品 " + productId + " 的详细信息")
                .tools(new ProductTool())
                .call()
                .content();
    }

    /**
     * 产品工具类
     */
    public static class ProductTool {

        private static final Map<String, Product> PRODUCT_DB = new HashMap<>();

        static {
            PRODUCT_DB.put("P001", new Product("P001", "iPhone 15 Pro", "手机", 8999.00, 100));
            PRODUCT_DB.put("P002", new Product("P002", "MacBook Pro 14", "笔记本", 14999.00, 50));
            PRODUCT_DB.put("P003", new Product("P003", "AirPods Pro 2", "耳机", 1899.00, 200));
            PRODUCT_DB.put("P004", new Product("P004", "iPad Air", "平板", 4799.00, 80));
            PRODUCT_DB.put("P005", new Product("P005", "Apple Watch S9", "手表", 2999.00, 150));
        }

        @Tool(name = "getProductById", description = "根据产品ID查询产品信息")
        public Product getProductById(
                @ToolParam(description = "产品ID，如: P001") String productId) {
            log.info("查询产品: {}", productId);
            return PRODUCT_DB.getOrDefault(productId,
                    new Product(productId, "未知产品", "未知类别", 0.0, 0));
        }

        @Tool(name = "searchProducts", description = "按类别搜索产品")
        public List<Product> searchProducts(
                @ToolParam(description = "产品类别，如: 手机、笔记本") String category) {
            log.info("搜索产品类别: {}", category);

            List<Product> results = new ArrayList<>();
            for (Product p : PRODUCT_DB.values()) {
                if (p.category().equalsIgnoreCase(category)) {
                    results.add(p);
                }
            }
            return results;
        }

        @Tool(name = "getAllProducts", description = "获取所有产品列表")
        public List<Product> getAllProducts() {
            return new ArrayList<>(PRODUCT_DB.values());
        }

        public record Product(
                String id,
                String name,
                String category,
                double price,
                int stock
        ) {}
    }

    // ==================== 文件操作工具示例 ====================

    /**
     * 示例6：模拟文件操作
     * GET /tools/file/read?filename=test.txt
     */
    @GetMapping(value = "/file/read", produces = "text/html;charset=utf-8")
    public String readFile(@RequestParam String filename) {
        return chatClient.prompt()
                .user("读取文件 " + filename + " 的内容")
                .tools(new FileTool())
                .call()
                .content();
    }

    /**
     * 文件工具类
     */
    public static class FileTool {

        private static final Map<String, String> FILE_DB = new HashMap<>();

        static {
            FILE_DB.put("readme.txt", "欢迎使用 Spring AI 工具调用示例！\n\n本示例演示了多种工具的使用方法。");
            FILE_DB.put("config.json", "{\n  \"version\": \"1.0\",\n  \"enabled\": true\n}");
            FILE_DB.put("log.txt", "2024-01-15 10:30:00 - 系统启动\n2024-01-15 10:30:05 - 连接数据库成功");
        }

        @Tool(name = "readFile", description = "读取文件内容")
        public String readFile(
                @ToolParam(description = "文件名，如: readme.txt") String filename) {
            log.info("读取文件: {}", filename);

            String content = FILE_DB.get(filename);
            if (content == null) {
                return "错误：文件 '" + filename + "' 不存在";
            }
            return content;
        }

        @Tool(name = "listFiles", description = "列出所有可用文件")
        public List<String> listFiles() {
            return new ArrayList<>(FILE_DB.keySet());
        }

        @Tool(name = "writeFile", description = "写入文件内容")
        public String writeFile(
                @ToolParam(description = "文件名") String filename,
                @ToolParam(description = "文件内容") String content) {
            log.info("写入文件: {}", filename);
            FILE_DB.put(filename, content);
            return "文件 '" + filename + "' 写入成功";
        }
    }

    // ==================== 翻译工具示例 ====================

    /**
     * 示例7：翻译工具
     * GET /tools/translate?text=Hello&targetLang=中文
     */
    @GetMapping(value = "/translate", produces = "text/html;charset=utf-8")
    public String translate(@RequestParam String text, @RequestParam String targetLang) {
        return chatClient.prompt()
                .user("将 '" + text + "' 翻译成" + targetLang)
                .tools(new TranslationTool())
                .call()
                .content();
    }

    /**
     * 翻译工具类
     */
    public static class TranslationTool {

        private static final Map<String, Map<String, String>> DICTIONARY = new HashMap<>();

        static {
            Map<String, String> enToZh = new HashMap<>();
            enToZh.put("hello", "你好");
            enToZh.put("world", "世界");
            enToZh.put("spring", "春天");
            enToZh.put("ai", "人工智能");
            enToZh.put("tool", "工具");

            Map<String, String> zhToEn = new HashMap<>();
            zhToEn.put("你好", "hello");
            zhToEn.put("世界", "world");
            zhToEn.put("春天", "spring");
            zhToEn.put("人工智能", "AI");
            zhToEn.put("工具", "tool");

            DICTIONARY.put("中文", enToZh);
            DICTIONARY.put("英文", zhToEn);
        }

        @Tool(name = "translate", description = "翻译文本到目标语言")
        public String translate(
                @ToolParam(description = "要翻译的文本") String text,
                @ToolParam(description = "目标语言：中文、英文、日文、法文") String targetLanguage) {
            log.info("翻译 '{}' 到 {}", text, targetLanguage);

            String lowerText = text.toLowerCase();
            Map<String, String> dict = DICTIONARY.get(targetLanguage);

            if (dict != null && dict.containsKey(lowerText)) {
                return dict.get(lowerText);
            }

            // 模拟翻译
            return "[模拟翻译] " + text + " -> " + targetLanguage;
        }

        @Tool(name = "detectLanguage", description = "检测文本语言")
        public String detectLanguage(
                @ToolParam(description = "要检测的文本") String text) {
            if (text.matches(".*[\\u4e00-\\u9fa5].*")) {
                return "中文";
            } else if (text.matches(".*[a-zA-Z].*")) {
                return "英文";
            }
            return "未知";
        }
    }

    // ==================== 复杂场景示例 ====================

    /**
     * 示例8：旅行规划助手
     * POST /tools/travel
     * Body: {"destination": "北京", "days": 3}
     */
    @PostMapping(value = "/travel", produces = "text/html;charset=utf-8")
    public String travelPlanner(@RequestBody Map<String, Object> request) {
        String destination = (String) request.getOrDefault("destination", "北京");
        int days = (int) request.getOrDefault("days", 3);

        log.info("旅行规划: {}, {}天", destination, days);

        return chatClient.prompt()
                .system("你是一个专业的旅行规划师。你可以查询天气、计算预算、推荐景点。请使用工具获取实时信息。")
                .user("帮我规划一个去" + destination + "的" + days + "天旅行计划，包括天气情况和出行建议")
                .tools(new WeatherTool(), new CalculatorTool(), new DateTimeTool())
                .call()
                .content();
    }

    /**
     * 示例9：智能客服
     * POST /tools/support
     * Body: {"query": "iPhone 15 Pro 多少钱？有货吗？"}
     */
    @PostMapping(value = "/support", produces = "text/html;charset=utf-8")
    public String customerSupport(@RequestBody Map<String, String> request) {
        String query = request.getOrDefault("query", "你好");

        log.info("客服查询: {}", query);

        return chatClient.prompt()
                .system("你是一个电商客服助手。你可以查询产品信息、库存状态、帮助用户解决问题。" +
                        "如果用户询问产品，请使用产品查询工具获取准确信息。")
                .user(query)
                .tools(new ProductTool(), new DateTimeTool())
                .call()
                .content();
    }

    /**
     * 示例10：代码助手
     * POST /tools/code
     * Body: {"task": "计算斐波那契数列前10项的和"}
     */
    @PostMapping(value = "/code", produces = "text/html;charset=utf-8")
    public String codeAssistant(@RequestBody Map<String, String> request) {
        String task = request.getOrDefault("task", "Hello World");

        return chatClient.prompt()
                .system("你是一个编程助手。你可以帮助用户写代码、调试程序、解释算法。" +
                        "对于计算类问题，你可以使用计算工具验证结果。")
                .user("请帮我完成这个任务: " + task)
                .tools(new CalculatorTool())
                .call()
                .content();
    }
}
