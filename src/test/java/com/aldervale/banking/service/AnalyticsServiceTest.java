package com.aldervale.banking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.aldervale.banking.dto.CashFlowResponse;
import com.aldervale.banking.dto.MonthlySummaryResponse;
import com.aldervale.banking.entity.Category;
import com.aldervale.banking.repository.CategoryTotal;
import com.aldervale.banking.repository.TransactionRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    private static final String EMAIL = "alice@example.com";

    @Mock
    private TransactionRepository transactions;

    private AnalyticsService service;

    @BeforeEach
    void setUp() {
        service = new AnalyticsService(transactions,
                Clock.fixed(Instant.parse("2026-02-10T12:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void cashFlowCrossesYearBoundaryAndFillsEmptyMonths() {
        givenTotals(new CategoryTotal(2025, 12, Category.SALARY, new BigDecimal("1000.00")),
                new CategoryTotal(2026, 2, Category.GROCERIES, new BigDecimal("80.00")));

        List<CashFlowResponse> result = service.cashFlow(EMAIL, 3);

        assertThat(result).containsExactly(
                new CashFlowResponse(YearMonth.of(2025, 12), new BigDecimal("1000.00"), new BigDecimal("0.00")),
                new CashFlowResponse(YearMonth.of(2026, 1), new BigDecimal("0.00"), new BigDecimal("0.00")),
                new CashFlowResponse(YearMonth.of(2026, 2), new BigDecimal("0.00"), new BigDecimal("80.00")));
    }

    @Test
    void monthlySummaryRanksCategoriesAndIgnoresOwnTransfers() {
        givenTotals(new CategoryTotal(2026, 1, Category.HOUSING, new BigDecimal("500.00")),
                new CategoryTotal(2026, 2, Category.SALARY, new BigDecimal("1000.00")),
                new CategoryTotal(2026, 2, Category.DINING, new BigDecimal("100.00")),
                new CategoryTotal(2026, 2, Category.HOUSING, new BigDecimal("200.00")),
                new CategoryTotal(2026, 2, Category.OWN_TRANSFER, new BigDecimal("400.00")));

        MonthlySummaryResponse summary = service.monthlySummary(EMAIL, null);

        assertThat(summary.month()).isEqualTo(YearMonth.of(2026, 2));
        assertThat(summary.expenses()).isEqualByComparingTo("300.00");
        assertThat(summary.net()).isEqualByComparingTo("700.00");
        assertThat(summary.previousMonthExpenses()).isEqualByComparingTo("500.00");
        assertThat(summary.categories()).extracting("category")
                .containsExactly(Category.HOUSING, Category.DINING);
        assertThat(summary.categories().getFirst().share()).isEqualByComparingTo("66.7");
    }

    @Test
    void monthWithoutTransactionsIsAllZero() {
        givenTotals();

        MonthlySummaryResponse summary = service.monthlySummary(EMAIL, YearMonth.of(2026, 1));

        assertThat(summary.expenses()).isEqualByComparingTo("0");
        assertThat(summary.categories()).isEmpty();
    }

    private void givenTotals(CategoryTotal... totals) {
        when(transactions.sumByMonthAndCategory(eq(EMAIL), any(), any())).thenReturn(List.of(totals));
    }
}
