package com.rikkei.mcp.security;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SafeSqlValidator {

    private static final String[] FORBIDDEN_KEYWORDS = {
        "DROP", "DELETE", "UPDATE", "INSERT", "ALTER", "TRUNCATE", "GRANT", "REVOKE", "EXEC"
    };

    private static final Pattern LIMIT_PATTERN = Pattern.compile("(?i)\\bLIMIT\\s+(\\d+)");

    public static String validateAndSanitize(String rawSql) {
        if (rawSql == null || rawSql.trim().isEmpty()) {
            throw new SecurityException("Câu lệnh SQL không được để trống.");
        }

        String trimmed = rawSql.trim();

        if (!trimmed.toUpperCase().matches("^SELECT([\\s\\(].*|$)")) {
            throw new SecurityException("Chỉ cho phép thực thi câu lệnh SELECT tra cứu dữ liệu.");
        }

        if (trimmed.contains(";") || trimmed.contains("--") || trimmed.contains("/*") || trimmed.contains("*/")) {
            throw new SecurityException("Phát hiện ký tự nguy hiểm bị cấm: dấu chấm phẩy hoặc comment SQL.");
        }

        for (String keyword : FORBIDDEN_KEYWORDS) {
            Pattern pattern = Pattern.compile("(?i)\\b" + keyword + "\\b");
            if (pattern.matcher(trimmed).find()) {
                throw new SecurityException("Phát hiện từ khóa SQL nguy hiểm bị cấm: " + keyword);
            }
        }

        Matcher limitMatcher = LIMIT_PATTERN.matcher(trimmed);
        if (limitMatcher.find()) {
            long limitValue = Long.parseLong(limitMatcher.group(1));
            if (limitValue > 100) {
                return limitMatcher.replaceFirst("LIMIT 100");
            }
            return trimmed;
        } else {
            return trimmed + " LIMIT 100";
        }
    }
}
