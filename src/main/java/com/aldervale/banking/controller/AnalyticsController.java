package com.aldervale.banking.controller;

import com.aldervale.banking.dto.CashFlowResponse;
import com.aldervale.banking.dto.MonthlySummaryResponse;
import com.aldervale.banking.service.AnalyticsService;
import java.security.Principal;
import java.time.YearMonth;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/cash-flow")
    public List<CashFlowResponse> cashFlow(Principal principal, @RequestParam(defaultValue = "6") int months) {
        return analyticsService.cashFlow(principal.getName(), months);
    }

    /** @param month for example 2026-05; the current month when omitted */
    @GetMapping("/monthly-summary")
    public MonthlySummaryResponse monthlySummary(Principal principal,
                                                 @RequestParam(required = false) YearMonth month) {
        return analyticsService.monthlySummary(principal.getName(), month);
    }
}
