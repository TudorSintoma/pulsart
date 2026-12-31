package com.pulsart.sharelink;

import java.time.Instant;

/** The answer right after creating a link, and the only one that contains the secret. */
public class NewShareLinkDTO {

    private final Long id;
    private final Instant createdAt;
    private final String token;

    public NewShareLinkDTO(ShareLink link, String token) {
        this.id = link.getId();
        this.createdAt = link.getCreatedAt();
        this.token = token;
    }

    public Long getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getToken() {
        return token;
    }
}
