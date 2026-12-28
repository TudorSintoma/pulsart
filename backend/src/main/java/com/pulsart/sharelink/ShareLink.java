package com.pulsart.sharelink;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.Instant;

/** Lets a client open one commission without an account, until the creative switches it off. */
@Entity
public class ShareLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long commissionId;
    private String tokenHash;
    private Instant createdAt;
    private Instant revokedAt;

    protected ShareLink() {
        // for JPA
    }

    ShareLink(Long commissionId, String tokenHash) {
        this.commissionId = commissionId;
        this.tokenHash = tokenHash;
        this.createdAt = Instant.now();
    }

    boolean isActive() {
        return revokedAt == null;
    }

    /** Switching off twice keeps the original time. */
    void revoke() {
        if (isActive()) {
            revokedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getCommissionId() {
        return commissionId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
