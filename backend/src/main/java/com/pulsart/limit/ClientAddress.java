package com.pulsart.limit;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Where a request comes from. Online, a proxy stands between the browser and us, and passes the real
 * address on in a header. Only use a header that the proxy always sets itself, otherwise anyone can make one up.
 */
@Component
public class ClientAddress {

    private final String header;

    ClientAddress(@Value("${limits.client-address-header}") String header) {
        this.header = header.strip();
    }

    public String of(HttpServletRequest request) {
        String address = header.isEmpty() ? null : request.getHeader(header);
        return address == null || address.isBlank() ? request.getRemoteAddr() : address.strip();
    }
}
