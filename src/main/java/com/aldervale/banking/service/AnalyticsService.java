package com.aldervale.banking.service;

import com.aldervale.banking.dto.CashFlowResponse;
import com.aldervale.banking.dto.MonthlySummaryResponse;
import com.aldervale.banking.dto.MonthlySummaryResponse.CategorySpending;
import com.aldervale.banking.entity.Category;
import com.aldervale.banking.exception.BusinessRuleException;
import com.aldervale.banking.repository.CategoryTotal;
import com.aldervale.banking.repository.TransactionRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private static final int MAX_MONTHS = 12;
    private static final YearMonth EARLIEST_MONTH = YearMonth.of(2000, 1);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final TransactionRepository transactions;
    private final Clock clock;

    public AnalyticsService(TransactionRepository transactions, Clock clock) {
        this.transactions = transactions;
        this.clock = clock;
    }

    /** Income and spending per month, oldest first. Months without transactions are included as zero. */
    public List<CashFlowResponse> cashFlow(String email, int months) {
        int count = Math.clamp(months, 1, MAX_MONTHS);
        YearMonth last = YearMonth.now(clock);
        YearMonth first = last.minusMonths(count - 1L);
        List<CategoryTotal> totals = loadTotals(email, first, last);

        return IntStream.range(0, count)
                .mapToObj(first::plusMonths)
                .map(month -> new CashFlowResponse(month,
                        sum(totals, month, Category.Kind.INCOME),
                        sum(totals, month, Category.Kind.EXPENSE)))
                .toList();
    }

    public MonthlySummaryResponse monthlySummary(String email, YearMonth requestedMonth) {
        YearMonth current = YearMonth.now(clock);
        YearMonth month = requestedMonth == null ? current : requestedMonth;
        if (month.isBefore(EARLIEST_MONTH) || month.isAfter(current)) {
            throw new BusinessRuleException("Choose a month between " + EARLIEST_MONTH + " and " + current);
        }
        YearMonth previous = month.minusMonths(1);
        List<CategoryTotal> totals = loadTotals(email, previous, month);

        BigDecimal income = sum(totals, month, Category.Kind.INCOME);
        BigDecimal expenses = sum(totals, month, Category.Kind.EXPENSE);
        List<CategorySpending> categories = totals.stream()
                .filter(total -> isIn(total, month) && total.category().getKind() == Category.Kind.EXPENSE)
                .sorted(Comparator.comparing(CategoryTotal::total).reversed())
                .map(total -> new CategorySpending(total.category(), total.total(),
                        percentage(total.total(), expenses)))
                .toList();

        return new MonthlySummaryResponse(month, income, expenses, income.subtract(expenses),
                sum(totals, previous, Category.Kind.EXPENSE), categories);
    }

    private List<CategoryTotal> loadTotals(String email, YearMonth first, YearMonth last) {
        return transactions.sumByMonthAndCategory(email,
                first.atDay(1).atStartOfDay(), last.plusMonths(1).atDay(1).atStartOfDay());
    }

    private static BigDecimal sum(List<CategoryTotal> totals, YearMonth month, Category.Kind kind) {
        return totals.stream()
                .filter(total -> isIn(total, month) && total.category().getKind() == kind)
                .map(CategoryTotal::total)
                .reduce(ZERO, BigDecimal::add);
    }

    private static boolean isIn(CategoryTotal total, YearMonth month) {
        return total.year() == month.getYear() && total.month() == month.getMonthValue();
    }

    private static BigDecimal percentage(BigDecimal part, BigDecimal whole) {
        return part.multiply(HUNDRED).divide(whole, 1, RoundingMode.HALF_UP);
    }
}
