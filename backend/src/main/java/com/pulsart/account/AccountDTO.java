package com.pulsart.account;

/** What the browser gets to see of an account. Never the password hash. */
public class AccountDTO {

    private final Long id;
    private final String email;
    private final String displayName;

    public AccountDTO(Account account) {
        this.id = account.getId();
        this.email = account.getEmail();
        this.displayName = account.getDisplayName();
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }
}
