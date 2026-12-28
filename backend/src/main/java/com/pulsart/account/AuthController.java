package com.pulsart.account;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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

    record SignUpRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email")
            @Size(max = 254, message = "Email is too long")
            String email,

            @NotBlank(message = "Name is required")
            @Size(max = 100, message = "Name can have at most 100 characters")
            String displayName,

            @NotNull(message = "Password is required")
            @Size(min = 10, message = "Password needs at least 10 characters")
            String password) {
    }

    record AccountResponse(Long id, String email, String displayName) {
        static AccountResponse from(Account account) {
            return new AccountResponse(account.getId(), account.getEmail(), account.getDisplayName());
        }
    }

    private final AccountService accounts;

    AuthController(AccountService accounts) {
        this.accounts = accounts;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    AccountResponse signUp(@Valid @RequestBody SignUpRequest request) {
        return AccountResponse.from(accounts.signUp(request.email(), request.displayName(), request.password()));
    }

    @GetMapping("/me")
    AccountResponse me(@AuthenticationPrincipal CurrentUser user) {
        return AccountResponse.from(accounts.get(user.getId()));
    }
}
