package com.pulsart.account;

import org.springframework.security.core.userdetails.User;

import java.io.Serial;
import java.util.List;

/** The signed-in creative, as stored in the session. */
public class CurrentUser extends User {

    /** Sessions are saved in the database. Without this, changing this class could break them. */
    @Serial
    private static final long serialVersionUID = 1L;

    private final Long id;

    CurrentUser(Account account) {
        super(account.getEmail(), account.getPasswordHash(), List.of());
        this.id = account.getId();
    }

    public Long getId() {
        return id;
    }
}
