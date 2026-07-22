package com.ht.demospringai.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.converter.ListOutputConverter;
import org.springframework.ai.converter.MapOutputConverter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 结构化输出转换器示例控制器
 * 演示 Spring AI 中将 AI 文本响应转换为结构化 Java 对象的各种方式
 */
@Slf4j
@RestController
@RequestMapping("/structured")
@RequiredArgsConstructor
public class StructuredOutputController {

    private final ChatClient chatClient;

    // ==================== 1. 使用 entity() 方法（推荐方式）====================

    /**
     * 1.1 基础实体映射 - 使用 Record 自动转换
     * 示例：/structured/movie?title=Inception
     */
    @GetMapping("/movie")
    public MovieResponse getMovieInfo(@RequestParam String title) {
        log.debug("获取电影信息 - 标题: {}", title);

        // 使用 Record 定义目标结构
        record MovieInfo(String title, String director, int year, double rating, List<String> genres) {}

        MovieInfo movie = chatClient.prompt()
                .user("请提供电影 '" + title + "' 的详细信息，包括导演、上映年份、评分（1-10）和类型列表")
                .call()
                .entity(MovieInfo.class);

        return new MovieResponse(movie.title(), movie.director(), movie.year(), movie.rating(), movie.genres());
    }

    /**
     * 1.2 嵌套复杂对象映射
     * 示例：/structured/company?name=Apple
     */
    @GetMapping("/company")
    public CompanyResponse getCompanyInfo(@RequestParam String name) {
        log.debug("获取公司信息 - 公司名: {}", name);

        // 嵌套 Record 定义
        record Address(String street, String city, String country, String zipCode) {}
        record Employee(String name, String position, String department) {}
        record CompanyInfo(
                String name,
                String industry,
                int foundedYear,
                Address headquarters,
                List<Employee> keyEmployees,
                double marketCap) {}

        CompanyInfo company = chatClient.prompt()
                .user("提供公司 '" + name + "' 的详细信息，包括行业、成立年份、总部地址、关键员工和市值")
                .call()
                .entity(CompanyInfo.class);

        return new CompanyResponse(
                company.name(),
                company.industry(),
                company.foundedYear(),
                company.headquarters(),
                company.keyEmployees(),
                company.marketCap()
        );
    }

    // ==================== 2. 使用结构化输出转换器接口 ====================

    /**
     * 2.1 BeanOutputConverter - 显式使用转换器
     * 示例：/structured/book?title=三体
     */
    @GetMapping("/book")
    public BookResponse getBookInfo(@RequestParam String title) {
        log.debug("获取书籍信息 - 书名: {}", title);

        // 定义目标类型
        record BookInfo(String title, String author, int publishYear, String isbn, List<String> tags) {}

        // 创建转换器
        BeanOutputConverter<BookInfo> converter = new BeanOutputConverter<>(BookInfo.class);

        // 获取格式说明（自动生成的 JSON Schema）
        String format = converter.getFormat();
        log.debug("生成的格式要求: {}", format);

        // 调用 AI，将格式要求附加到提示词
        String content = chatClient.prompt()
                .user("请推荐一本书 '" + title + "'，并以以下 JSON 格式返回：" + format)
                .call()
                .content();

        // 手动转换
        BookInfo book = converter.convert(content);

        return new BookResponse(book.title(), book.author(), book.publishYear(), book.isbn(), book.tags());
    }

    /**
     * 2.2 MapOutputConverter - 动态字段映射
     * 示例：/structured/product?productName=iPhone%2015
     */
    @GetMapping("/product")
    public Map<String, Object> getProductAttributes(@RequestParam String productName) {
        log.debug("获取产品属性 - 产品名: {}", productName);

        // 适用于字段不固定的场景
        MapOutputConverter converter = new MapOutputConverter();

        String format = converter.getFormat();

        String content = chatClient.prompt()
                .user("分析产品 '" + productName + "' 的各种属性（如价格、重量、尺寸、颜色选项等），" +
                        "以 JSON 格式返回，Schema: " + format)
                .call()
                .content();

        Map<String, Object> attributes = converter.convert(content);

        return attributes;
    }

    /**
     * 2.3 ListOutputConverter - 列表转换
     * 示例：/structured/suggestions?topic=Java%20学习
     */
    @GetMapping("/suggestions")
    public List<String> getSuggestions(@RequestParam String topic) {
        log.debug("获取建议列表 - 主题: {}", topic);

        ListOutputConverter converter = new ListOutputConverter();

        String content = chatClient.prompt()
                .user("列出关于 '" + topic + "' 的 5 条建议，以逗号分隔的列表形式返回")
                .call()
                .content();

        return converter.convert(content);
    }

    // ==================== 3. 实际应用场景 ====================

    /**
     * 4.1 代码审查结果结构化
     * 示例：POST /structured/code-review
     * Body: { "code": "public void test() { ... }" }
     */
    @PostMapping("/code-review")
    public CodeReviewResult reviewCode(@RequestBody CodeReviewRequest request) {
        log.debug("代码审查请求");

        record ReviewInfo(
                int score,
                List<String> issues,
                List<String> suggestions,
                String securityAssessment) {}

        ReviewInfo review = chatClient.prompt()
                .user("请审查以下代码并给出结构化反馈：\n```java\n" + request.code() + "\n```")
                .call()
                .entity(ReviewInfo.class);

        return new CodeReviewResult(
                review.score(),
                review.issues(),
                review.suggestions(),
                review.securityAssessment()
        );
    }

    /**
     * 4.2 API 文档生成
     * 示例：/structured/api-doc?endpoint=/users&method=GET
     */
    @GetMapping("/api-doc")
    public ApiDocumentation generateApiDoc(
            @RequestParam String endpoint,
            @RequestParam String method) {
        log.debug("生成 API 文档 - 端点: {}, 方法: {}", endpoint, method);

        record ParameterInfo(String name, String type, boolean required, String description) {}
        record ResponseInfo(String status, String description, String example) {}
        record ApiDocInfo(
                String endpoint,
                String method,
                String description,
                List<ParameterInfo> parameters,
                List<ResponseInfo> responses) {}

        ApiDocInfo doc = chatClient.prompt()
                .user("为 API 端点 '" + method + " " + endpoint + "' 生成完整的文档，" +
                        "包括描述、请求参数和响应信息")
                .call()
                .entity(ApiDocInfo.class);

        return new ApiDocumentation(
                doc.endpoint(),
                doc.method(),
                doc.description(),
                doc.parameters(),
                doc.responses()
        );
    }

    // ==================== 内部记录类定义 ====================

    public record MovieResponse(String title, String director, int year, double rating, List<String> genres) {}

    public record CompanyResponse(String name, String industry, int foundedYear,
                                  Object headquarters, Object keyEmployees, double marketCap) {}

    public record BookResponse(String title, String author, int publishYear, String isbn, List<String> tags) {}

    public record CodeReviewRequest(String code) {}

    public record CodeReviewResult(int score, List<String> issues, List<String> suggestions, String securityAssessment) {}

    public record ApiDocumentation(String endpoint, String method, String description,
                                   List<?> parameters, List<?> responses) {}
}
