package com.pulsart.account;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** One code for everyone who may sign up. Without one in the settings, signing up is open. */
@Component
class InviteCode {

    private final String code;

    InviteCode(@Value("${signup.invite-code}") String code) {
        this.code = code.strip();
    }

    boolean isRequired() {
        return !code.isEmpty();
    }

    void check(String given) {
        if (isRequired() && !matches(given)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This invite code is not valid");
        }
    }

    /** Takes equally long for every wrong code, so the time does not help with guessing. */
    private boolean matches(String given) {
        return given != null && MessageDigest.isEqual(
                code.getBytes(StandardCharsets.UTF_8), given.strip().getBytes(StandardCharsets.UTF_8));
    }
}
