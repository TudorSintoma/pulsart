package com.pulsart.sharelink;

import java.time.Instant;

/** A link in the list. It cannot contain the secret, because only its hash is stored. */
public class ShareLinkDTO {

    private final Long id;
    private final Instant createdAt;

    public ShareLinkDTO(ShareLink link) {
        this.id = link.getId();
        this.createdAt = link.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
