package com.example.shop_app.admin.api;

import com.example.shop_app.admin.api.dto.DashboardResponse;
import com.example.shop_app.admin.application.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {
    private final DashboardService dashboardService;

    @GetMapping
    public DashboardResponse getDashboard(){
        return dashboardService.getDashboard();
    }




}
