package com.aldervale.banking.dto;

import java.math.BigDecimal;
import java.time.YearMonth;

/** Income and spending of one calendar month. */
public record CashFlowResponse(YearMonth month, BigDecimal income, BigDecimal expenses) {
}
