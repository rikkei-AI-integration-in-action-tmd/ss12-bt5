package com.rikkei.mcp.tools;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rikkei.mcp.security.SafeSqlValidator;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Map;

@Component
public class DataAnalystTools {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.report.output-dir:C:/data/reports/}")
    private String outputDir;

    public DataAnalystTools(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Tool(name = "execute_read_only_query", description = "Kiểm duyệt an toàn và thực thi câu lệnh SQL SELECT tra cứu dữ liệu, trả về kết quả JSON danh sách bản ghi")
    public String executeReadOnlyQuery(
            @ToolParam(description = "Câu lệnh SQL SELECT đã qua tối ưu") String sqlQuery) {
        try {
            String sanitizedSql = SafeSqlValidator.validateAndSanitize(sqlQuery);
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sanitizedSql);
            return objectMapper.writeValueAsString(rows);
        } catch (SecurityException se) {
            return "{\"error\": \"Security Exception: " + se.getMessage() + "\"}";
        } catch (Exception e) {
            return "{\"error\": \"Database Query Execution Failed: " + e.getMessage() + "\"}";
        }
    }

    @Tool(name = "export_markdown_report", description = "Lưu trữ tệp báo cáo phân tích định dạng Markdown vào thư mục hệ thống an toàn")
    public String exportMarkdownReport(
            @ToolParam(description = "Tên tệp báo cáo, ví dụ: weekly_performance_report.md") String fileName,
            @ToolParam(description = "Nội dung báo cáo chi tiết theo cú pháp Markdown") String markdownContent) {
        if (fileName == null || fileName.trim().isEmpty()) {
            return "{\"error\": \"Tên tệp không được để trống.\"}";
        }

        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            return "{\"error\": \"Phát hiện nguy cơ Path Traversal trong tên tệp: " + fileName + "\"}";
        }

        try {
            Path dirPath = Paths.get(outputDir);
            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }

            Path targetFilePath = dirPath.resolve(fileName).normalize();
            if (!targetFilePath.startsWith(dirPath.normalize())) {
                return "{\"error\": \"Đường dẫn tệp nằm ngoài thư mục đích an toàn.\"}";
            }

            Files.writeString(targetFilePath, markdownContent, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            return "{\"status\": \"SUCCESS\", \"message\": \"Đã lưu trữ thành công báo cáo tại " + targetFilePath.toString().replace("\\", "/") + "\"}";
        } catch (IOException e) {
            return "{\"error\": \"Không thể ghi file báo cáo: " + e.getMessage() + "\"}";
        }
    }
}
