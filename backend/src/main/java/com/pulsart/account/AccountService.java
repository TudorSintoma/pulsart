package com.pulsart.account;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AccountService implements UserDetailsService {

    /** BCrypt cannot use more than this. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final AccountRepository accounts;
    private final PasswordEncoder passwordEncoder;

    AccountService(AccountRepository accounts, PasswordEncoder passwordEncoder) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
    }

    Account signUp(String email, String displayName, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is too long");
        }
        Account account = new Account(normalize(email), displayName.strip(), passwordEncoder.encode(password));
        try {
            return accounts.saveAndFlush(account);
        } catch (DataIntegrityViolationException e) {
            // The unique constraint decides, so two simultaneous sign-ups cannot both succeed
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists", e);
        }
    }

    Account get(Long id) {
        return accounts.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    /** Called by Spring Security during login. */
    @Override
    public CurrentUser loadUserByUsername(String email) {
        return accounts.findByEmail(normalize(email))
                .map(CurrentUser::new)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown email"));
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
