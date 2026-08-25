package com.rikkei.mcp.server;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.Map;

@Configuration
public class DataAnalystMcpServerConfig {

    private static final String LOGISTICS_SCHEMA_RESOURCE_URI = "resource://db/logistics-schema";

    private static final String LOGISTICS_SCHEMA_CONTENT = """
        -- CẤU TRÚC CƠ SỞ DỮ LIỆU LOGISTICS RIKKEIEXPRESS
        
        TABLE post_offices (
            id VARCHAR(10) PRIMARY KEY,      -- Mã bưu cục (VD: PO-HN01, PO-SG01)
            name VARCHAR(100) NOT NULL,      -- Tên bưu cục
            city VARCHAR(50) NOT NULL,       -- Thành phố trực thuộc
            region VARCHAR(20) NOT NULL      -- Vùng miền (Bắc, Trung, Nam)
        );
        
        TABLE deliveries (
            id VARCHAR(20) PRIMARY KEY,      -- Mã định danh đơn hàng
            tracking_code VARCHAR(20) UNIQUE NOT NULL, -- Mã vận đơn
            post_office_id VARCHAR(10) REFERENCES post_offices(id), -- Bưu cục phụ trách
            status VARCHAR(20) NOT NULL,     -- Trạng thái: 'DELIVERED', 'DELAYED', 'IN_TRANSIT', 'CANCELLED'
            created_at TIMESTAMP NOT NULL,   -- Thời điểm tạo đơn
            delivered_at TIMESTAMP,          -- Thời điểm giao hàng thực tế
            shipping_fee DECIMAL(10,2) NOT NULL -- Cước phí vận chuyển
        );
        """;

    @Bean
    public Map<String, String> mcpResourceRegistry() {
        return Map.of(LOGISTICS_SCHEMA_RESOURCE_URI, LOGISTICS_SCHEMA_CONTENT);
    }
}
