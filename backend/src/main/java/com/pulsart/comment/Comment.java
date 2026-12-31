package com.pulsart.comment;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.Instant;

/** Feedback on one version, about one moment or a time range. */
@Entity
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long versionId;
    private String authorName;
    private String text;
    // Integer and not int, because both can be empty
    private Integer startMs;
    private Integer endMs;
    private Instant createdAt;

    protected Comment() {
        // for JPA
    }

    Comment(Long versionId, String authorName, String text, Integer startMs, Integer endMs) {
        this.versionId = versionId;
        this.authorName = authorName;
        this.text = text;
        this.startMs = startMs;
        this.endMs = endMs;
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

    public Instant getCreatedAt() {
        return createdAt;
    }
}
