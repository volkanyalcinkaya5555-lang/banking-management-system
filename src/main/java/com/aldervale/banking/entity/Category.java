package com.aldervale.banking.entity;

/**
 * Describes what a transaction was for. The {@link Kind} decides how it is counted in the
 * analytics: transfers between a customer's own accounts are neither income nor spending.
 */
public enum Category {
    SALARY(Kind.INCOME),
    OTHER_INCOME(Kind.INCOME),
    TRANSFER_RECEIVED(Kind.INCOME),

    HOUSING(Kind.EXPENSE),
    GROCERIES(Kind.EXPENSE),
    UTILITIES(Kind.EXPENSE),
    TRANSPORT(Kind.EXPENSE),
    DINING(Kind.EXPENSE),
    SHOPPING(Kind.EXPENSE),
    ENTERTAINMENT(Kind.EXPENSE),
    HEALTH(Kind.EXPENSE),
    OTHER_EXPENSE(Kind.EXPENSE),

    OWN_TRANSFER(Kind.INTERNAL);

    public enum Kind { INCOME, EXPENSE, INTERNAL }

    private final Kind kind;

    Category(Kind kind) {
        this.kind = kind;
    }

    public Kind getKind() {
        return kind;
    }
}
