package com.pulsart.account;

import com.pulsart.limit.ClientAddress;
import com.pulsart.limit.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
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
    private final InviteCode inviteCode;
    private final RateLimiter signUpsPerAddress;
    private final ClientAddress clientAddress;

    AuthController(AccountService accounts, InviteCode inviteCode, RateLimiter signUpsPerAddress,
                   ClientAddress clientAddress) {
        this.accounts = accounts;
        this.inviteCode = inviteCode;
        this.signUpsPerAddress = signUpsPerAddress;
        this.clientAddress = clientAddress;
    }

    @GetMapping("/signup")
    SignUpOptionsDTO signUpOptions() {
        return new SignUpOptionsDTO(inviteCode.isRequired());
    }

    /** Checks the code first, so strangers cannot find out which emails have an account. */
    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    AccountDTO signUp(@Valid @RequestBody SignUpDTO request, HttpServletRequest http) {
        signUpsPerAddress.use(clientAddress.of(http));
        inviteCode.check(request.getInviteCode());
        return new AccountDTO(accounts.signUp(request.getEmail(), request.getDisplayName(), request.getPassword()));
    }

    @GetMapping("/me")
    AccountDTO me(@AuthenticationPrincipal CurrentUser user) {
        return new AccountDTO(accounts.get(user.getId()));
    }
}
