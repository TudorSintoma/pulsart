package com.pulsart.config;

import com.pulsart.limit.ClientAddress;
import com.pulsart.limit.RateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

/**
 * Session-based login. The session id lives in an HttpOnly cookie, so scripts on the page cannot
 * read it, unlike a token in localStorage. Browsers send cookies automatically, which is why
 * CSRF protection has to stay on.
 */
@Configuration
public class SecurityConfig {

    static final String LOGIN_URL = "/api/auth/login";

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, RateLimiter loginsPerEmail, RateLimiter loginsPerAddress,
                                            ClientAddress clientAddress) throws Exception {
        return http
                .csrf(csrf -> csrf.spa())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, FrontendConfig.PUBLIC_PAGES).permitAll()
                        .requestMatchers("/api/auth/signup").permitAll()
                        // Clients have no account: the secret in the link is checked instead
                        .requestMatchers(HttpMethod.GET, "/api/shared/*", "/api/shared/*/versions/*/comments").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/shared/*/versions/*/comments",
                                "/api/shared/*/versions/*/request-changes", "/api/shared/*/versions/*/approve").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(new LoginLimitFilter(loginsPerEmail, loginsPerAddress, clientAddress),
                        UsernamePasswordAuthenticationFilter.class)
                // Also gives the user a new session id on login, which prevents session fixation
                .formLogin(login -> login
                        .loginProcessingUrl(LOGIN_URL)
                        .usernameParameter("email")
                        .successHandler((request, response, user) -> response.setStatus(HttpStatus.NO_CONTENT.value()))
                        .failureHandler((request, response, error) -> response.setStatus(HttpStatus.UNAUTHORIZED.value())))
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                // Answer 401 instead of redirecting to a login page: the frontend decides what to show
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .requestCache(RequestCacheConfigurer::disable)
                .build();
    }
}
