package com.pulsart.commission;

import java.time.Instant;

/** What the creative gets to see of a commission. */
public class CommissionDTO {

    private final Long id;
    private final String title;
    private final String clientName;
    private final Commission.Type type;
    private final Commission.Status status;
    private final int revisionsIncluded;
    private final int revisionsUsed;
    private final Instant createdAt;

    public CommissionDTO(Commission commission) {
        this.id = commission.getId();
        this.title = commission.getTitle();
        this.clientName = commission.getClientName();
        this.type = commission.getType();
        this.status = commission.getStatus();
        this.revisionsIncluded = commission.getRevisionsIncluded();
        this.revisionsUsed = commission.getRevisionsUsed();
        this.createdAt = commission.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getClientName() {
        return clientName;
    }

    public Commission.Type getType() {
        return type;
    }

    public Commission.Status getStatus() {
        return status;
    }

    public int getRevisionsIncluded() {
        return revisionsIncluded;
    }

    public int getRevisionsUsed() {
        return revisionsUsed;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
