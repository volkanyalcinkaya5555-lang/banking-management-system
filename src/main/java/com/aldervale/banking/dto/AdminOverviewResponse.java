package com.aldervale.banking.dto;

import java.math.BigDecimal;

public record AdminOverviewResponse(long customers, long accounts, long transactions, BigDecimal totalDeposits) {
}
