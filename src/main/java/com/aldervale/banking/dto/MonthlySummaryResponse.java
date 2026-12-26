package com.aldervale.banking.dto;

import com.aldervale.banking.entity.Category;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public record MonthlySummaryResponse(YearMonth month, BigDecimal income, BigDecimal expenses, BigDecimal net,
                                     BigDecimal previousMonthExpenses, List<CategorySpending> categories) {

    /** @param share percentage of the month's total spending, with one decimal */
    public record CategorySpending(Category category, BigDecimal amount, BigDecimal share) {
    }
}
