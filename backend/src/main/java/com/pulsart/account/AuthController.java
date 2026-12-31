package com.pulsart.account;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Login and logout are handled by Spring Security, see SecurityConfig. */
@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final AccountService accounts;

    AuthController(AccountService accounts) {
        this.accounts = accounts;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    AccountDTO signUp(@Valid @RequestBody SignUpDTO request) {
        return new AccountDTO(accounts.signUp(request.getEmail(), request.getDisplayName(), request.getPassword()));
    }

    @GetMapping("/me")
    AccountDTO me(@AuthenticationPrincipal CurrentUser user) {
        return new AccountDTO(accounts.get(user.getId()));
    }
}
