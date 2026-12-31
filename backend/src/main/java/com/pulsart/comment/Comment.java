package com.pulsart.comment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.Instant;

/** Feedback on one version, about a moment, a time range or a spot in the picture. */
@Entity
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long versionId;
    private String authorName;
    private String text;
    // Integer and Double, not int and double, because they can be empty
    private Integer startMs;
    private Integer endMs;
    // Named here, because Spring would look for "pinx" and "piny"
    @Column(name = "pin_x")
    private Double pinX;
    @Column(name = "pin_y")
    private Double pinY;
    private Instant createdAt;

    protected Comment() {
        // for JPA
    }

    Comment(Long versionId, String authorName, String text, Integer startMs, Integer endMs,
            Double pinX, Double pinY) {
        this.versionId = versionId;
        this.authorName = authorName;
        this.text = text;
        this.startMs = startMs;
        this.endMs = endMs;
        this.pinX = pinX;
        this.pinY = pinY;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getVersionId() {
        return versionId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getText() {
        return text;
    }

    /** Null for artwork, which has no time. */
    public Integer getStartMs() {
        return startMs;
    }

    /** Null if the comment is about one moment. */
    public Integer getEndMs() {
        return endMs;
    }

    /** From the left, in percent. Null without a pin. */
    public Double getPinX() {
        return pinX;
    }

    /** From the top, in percent. Null without a pin. */
    public Double getPinY() {
        return pinY;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
