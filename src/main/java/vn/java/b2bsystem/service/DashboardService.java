package vn.java.b2bsystem.service;

import vn.java.b2bsystem.dto.response.DashboardStatsResponse;
import vn.java.b2bsystem.dto.response.MonthlyRevenueResponse;

import java.util.List;

public interface DashboardService {
    DashboardStatsResponse getDashboardStats();
    List<MonthlyRevenueResponse> getMonthlyRevenueChart();
}
