package com.pulsart.commission;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Entity
public class Commission {

    public enum Type { AUDIO, VIDEO, ARTWORK }

    public enum Status { IN_PROGRESS, IN_REVIEW, APPROVED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long creativeId;
    private String title;
    private String clientName;
    @Enumerated(EnumType.STRING)
    private Type type;
    @Enumerated(EnumType.STRING)
    private Status status;
    private int revisionsIncluded;
    private int revisionsUsed;
    private Instant createdAt;

    protected Commission() {
        // for JPA
    }

    Commission(Long creativeId, String title, String clientName, Type type, int revisionsIncluded) {
        this.creativeId = creativeId;
        this.title = title;
        this.clientName = clientName;
        this.type = type;
        this.status = Status.IN_PROGRESS;
        this.revisionsIncluded = revisionsIncluded;
        this.createdAt = Instant.now();
    }

    /** The creative: "Ready for review". */
    public void markReadyForReview() {
        move(Status.IN_PROGRESS, Status.IN_REVIEW);
    }

    /** The client: "Request changes". Uses one revision, also when none are left. */
    public void requestChanges() {
        move(Status.IN_REVIEW, Status.IN_PROGRESS);
        revisionsUsed++;
    }

    /** The client: "Approve". Nothing leads out of APPROVED, so this is final. */
    public void approve() {
        move(Status.IN_REVIEW, Status.APPROVED);
    }

    /** The only place that changes the status. Any other move answers 409. */
    private void move(Status from, Status to) {
        if (status != from) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This is not possible now. Please reload and try again");
        }
        status = to;
    }

    public Long getId() {
        return id;
    }

    public Long getCreativeId() {
        return creativeId;
    }

    public String getTitle() {
        return title;
    }

    public String getClientName() {
        return clientName;
    }

    public Type getType() {
        return type;
    }

    public Status getStatus() {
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
