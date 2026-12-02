package vn.java.b2bsystem.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.java.b2bsystem.dto.response.DashboardStatsResponse;
import vn.java.b2bsystem.dto.response.HttpResponse;
import vn.java.b2bsystem.dto.response.MonthlyRevenueResponse;
import vn.java.b2bsystem.service.DashboardService;

import java.util.List;

import static java.time.LocalDateTime.now;
import static java.util.Map.of;
import static org.springframework.http.HttpStatus.OK;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "6. Dashboard Analytics", description = "Chỉ số doanh thu, công nợ, khách hàng mới và tăng trưởng")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/stats")
    @Operation(summary = "Lấy số liệu thống kê bảng điều khiển")
    public ResponseEntity<HttpResponse> getDashboardStats() {
        DashboardStatsResponse stats = dashboardService.getDashboardStats();
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("stats", stats))
                        .message("Lấy số liệu thống kê bảng điều khiển thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }

    @GetMapping("/revenue-chart")
    @Operation(summary = "Lấy dữ liệu xu hướng doanh thu theo các tháng")
    public ResponseEntity<HttpResponse> getMonthlyRevenueChart() {
        List<MonthlyRevenueResponse> chartData = dashboardService.getMonthlyRevenueChart();
        return ResponseEntity.ok()
                .body(HttpResponse.builder()
                        .timeStamp(now().toString())
                        .data(of("chartData", chartData))
                        .message("Lấy dữ liệu biểu đồ doanh thu thành công")
                        .status(OK)
                        .statusCode(OK.value())
                        .build());
    }
}
