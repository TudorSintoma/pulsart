package com.pulsart.config;

import com.pulsart.limit.ClientAddress;
import com.pulsart.limit.RateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Locale;

/** Stops guessing passwords: for one account, and for many accounts from one address. */
class LoginLimitFilter extends OncePerRequestFilter {

    private static final int MAX_EMAIL_LENGTH = 254;

    /** Understands addresses the same way as the login itself, so writing it differently does not skip the limit. */
    private final RequestMatcher login =
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, SecurityConfig.LOGIN_URL);
    private final RateLimiter perEmail;
    private final RateLimiter perAddress;
    private final ClientAddress clientAddress;

    LoginLimitFilter(RateLimiter perEmail, RateLimiter perAddress, ClientAddress clientAddress) {
        this.perEmail = perEmail;
        this.perAddress = perAddress;
        this.clientAddress = clientAddress;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !login.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String address = clientAddress.of(request);
        String email = email(request);
        try {
            perAddress.use(address);
            perEmail.use(email);
        } catch (ResponseStatusException e) {
            // Spring only turns exceptions from controllers into an answer, so do it here
            response.setStatus(e.getStatusCode().value());
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.getWriter().write("{\"detail\": \"" + e.getReason() + "\"}");
            return;
        }
        chain.doFilter(request, response);
        // Only wrong logins count
        if (response.getStatus() == HttpStatus.NO_CONTENT.value()) {
            perEmail.reset(email);
            perAddress.giveBack(address);
        }
    }

    /** The same email in capitals is the same account. Cut off, so nobody can fill the memory with long ones. */
    private static String email(HttpServletRequest request) {
        String email = request.getParameter("email");
        if (email == null) {
            return "";
        }
        String normalized = email.strip().toLowerCase(Locale.ROOT);
        return normalized.substring(0, Math.min(normalized.length(), MAX_EMAIL_LENGTH));
    }
}
