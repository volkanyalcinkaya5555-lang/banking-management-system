package com.aldervale.banking.repository;

import com.aldervale.banking.entity.Category;
import java.math.BigDecimal;

/** Sum of a customer's transactions for one category in one calendar month. */
public record CategoryTotal(int year, int month, Category category, BigDecimal total) {
}
