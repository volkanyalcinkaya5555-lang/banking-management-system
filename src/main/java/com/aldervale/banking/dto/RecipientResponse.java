package com.aldervale.banking.dto;

/** What a sender may see about someone else's account: "Emma C.", never the balance or email. */
public record RecipientResponse(String accountNumber, String displayName) {

    public static RecipientResponse of(String accountNumber, String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        String displayName = parts.length == 1
                ? parts[0]
                : parts[0] + " " + Character.toString(parts[parts.length - 1].codePointAt(0)) + ".";
        return new RecipientResponse(accountNumber, displayName);
    }
}
