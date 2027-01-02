package com.pulsart.comment;

import java.time.Instant;

/** A comment as the creative and the client see it. */
public class CommentDTO {

    private final Long id;
    private final String authorName;
    private final String text;
    private final Integer startMs;
    private final Integer endMs;
    private final Double pinX;
    private final Double pinY;
    private final Comment.Priority priority;
    private final Instant createdAt;

    public CommentDTO(Comment comment) {
        this.id = comment.getId();
        this.authorName = comment.getAuthorName();
        this.text = comment.getText();
        this.startMs = comment.getStartMs();
        this.endMs = comment.getEndMs();
        this.pinX = comment.getPinX();
        this.pinY = comment.getPinY();
        this.priority = comment.getPriority();
        this.createdAt = comment.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getText() {
        return text;
    }

    public Integer getStartMs() {
        return startMs;
    }

    public Integer getEndMs() {
        return endMs;
    }

    public Double getPinX() {
        return pinX;
    }

    public Double getPinY() {
        return pinY;
    }

    public Comment.Priority getPriority() {
        return priority;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
