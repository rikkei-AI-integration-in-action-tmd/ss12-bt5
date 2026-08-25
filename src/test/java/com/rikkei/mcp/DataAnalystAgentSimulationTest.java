package com.rikkei.mcp;

import com.rikkei.mcp.agent.DataAnalystAgentService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class DataAnalystAgentSimulationTest {

    @Autowired
    private DataAnalystAgentService agentService;

    @Test
    @DisplayName("Verify end-to-end 4-stage Agent Loop execution via MCP")
    public void testFullAgentLoopSimulation() {
        // Giai đoạn 1: Context Discovery (Đọc Schema)
        String schema = agentService.readSchemaResource("resource://db/logistics-schema");
        Assertions.assertNotNull(schema);
        Assertions.assertTrue(schema.contains("post_offices"));
        Assertions.assertTrue(schema.contains("deliveries"));

        // Giai đoạn 2: Planning & SQL Query Execution
        String sql = """
            SELECT p.id AS post_office_id, p.name AS post_office_name, p.city, p.region,
                   COUNT(d.id) AS total_deliveries,
                   SUM(CASE WHEN d.status = 'DELIVERED' THEN 1 ELSE 0 END) AS delivered_count,
                   SUM(CASE WHEN d.status = 'DELAYED' THEN 1 ELSE 0 END) AS delayed_count,
                   ROUND(CAST(SUM(CASE WHEN d.status = 'DELIVERED' THEN 1 ELSE 0 END) AS DOUBLE) * 100.0 / COUNT(d.id), 2) AS success_rate_pct,
                   ROUND(CAST(SUM(CASE WHEN d.status = 'DELAYED' THEN 1 ELSE 0 END) AS DOUBLE) * 100.0 / COUNT(d.id), 2) AS delay_rate_pct
            FROM post_offices p
            LEFT JOIN deliveries d ON p.id = d.post_office_id
            GROUP BY p.id, p.name, p.city, p.region
            ORDER BY delay_rate_pct DESC
            """;

        String jsonResult = agentService.executeQuery(sql);
        Assertions.assertNotNull(jsonResult);
        Assertions.assertTrue(jsonResult.contains("PO-SG02"));
        Assertions.assertTrue(jsonResult.contains("PO-DN01"));
        Assertions.assertTrue(jsonResult.contains("PO-HN01"));

        // Giai đoạn 3 & 4: Synthesis & Export Markdown Report
        String markdownReport = """
            # BÁO CÁO HIỆU SUẤT GIAO HÀNG TUẦN - RIKKEIEXPRESS
            
            ## 1. TỔNG QUAN HIỆU SUẤT BƯU CỤC
            - PO-SG02 (Bưu cục Bình Thạnh, TP.HCM): Tổng 4 đơn, Thành công 1 (25.0%), Trễ 3 (75.0%)
            - PO-DN01 (Bưu cục Hải Châu, Đà Nẵng): Tổng 3 đơn, Thành công 1 (33.33%), Trễ 2 (66.67%)
            - PO-HN01 (Bưu cục Cầu Giấy, Hà Nội): Tổng 4 đơn, Thành công 2 (50.0%), Trễ 2 (50.0%)
            - PO-HN02 (Bưu cục Hoàn Kiếm, Hà Nội): Tổng 2 đơn, Thành công 2 (100.0%), Trễ 0 (0.0%)
            - PO-SG01 (Bưu cục Quận 1, TP.HCM): Tổng 2 đơn, Thành công 2 (100.0%), Trễ 0 (0.0%)
            
            ## 2. TOP 3 BƯU CỤC CÓ TỶ LỆ TRỄ CAO NHẤT
            1. Bưu cục Bình Thạnh (PO-SG02): Tỷ lệ trễ 75.0%
            2. Bưu cục Hải Châu (PO-DN01): Tỷ lệ trễ 66.67%
            3. Bưu cục Cầu Giấy (PO-HN01): Tỷ lệ trễ 50.0%
            
            ## 3. NHẬN ĐỊNH NGUYÊN NHÂN VÀ KHUYẾN NGHỊ
            - Nguyên nhân: Tuyến giao thông tắc nghẽn giờ cao điểm và thiếu hụt nhân sự điều phối tại các điểm nóng.
            - Khuyến nghị: Tăng cường shipper cơ động và tối ưu thuật toán gom đơn.
            """;

        String exportResult = agentService.exportReport("weekly_performance_report.md", markdownReport);
        Assertions.assertNotNull(exportResult);
        Assertions.assertTrue(exportResult.contains("SUCCESS"));
    }
}
