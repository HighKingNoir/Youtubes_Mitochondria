package com.athena.Controller;

import com.athena.DTO.DashboardChangesRecord;
import com.athena.DTO.DashboardChartInfo;
import com.athena.Services.DashboardService;
import com.athena.Services.JwtService;
import com.auth0.jwt.JWT;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/Dashboard")
public class DashboardController {
    private final JwtService jwtService;
    private final DashboardService dashboardService;

    @GetMapping("/Chart/Year")
    public ResponseEntity<List<DashboardChartInfo>> getYearChartData(@RequestHeader("Authorization") String jwt) {
        return ResponseEntity.ok(dashboardService.getYearChartData(jwt));
    }

    @GetMapping("/Chart/Month")
    public ResponseEntity<List<DashboardChartInfo>> getMonthChartData(@RequestHeader("Authorization") String jwt) {
        return ResponseEntity.ok(dashboardService.getMonthChartData(jwt));
    }

    @GetMapping("/Chart/Week")
    public ResponseEntity<List<DashboardChartInfo>> getWeekChartData(@RequestHeader("Authorization") String jwt) {
        return ResponseEntity.ok(dashboardService.getWeekChartData(jwt));
    }

    @GetMapping("/Changes")
    public ResponseEntity<DashboardChangesRecord> getChanges(@RequestHeader("Authorization") String jwt) {
        return ResponseEntity.ok(dashboardService.getDashboardChanges(jwt));
    }
}
