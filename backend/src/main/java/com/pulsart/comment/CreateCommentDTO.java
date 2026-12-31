package com.pulsart.comment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** What a client sends to add a comment. */
public class CreateCommentDTO {

    @NotBlank(message = "Your name is required")
    @Size(max = 100, message = "Your name can have at most 100 characters")
    private String authorName;

    @NotBlank(message = "Please write a comment")
    @Size(max = 2000, message = "A comment can have at most 2000 characters")
    private String text;

    /** In milliseconds. Empty for artwork. */
    @PositiveOrZero(message = "The time cannot be negative")
    private Integer startMs;

    /** Only for a range. */
    private Integer endMs;

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public Integer getStartMs() {
        return startMs;
    }

    public void setStartMs(Integer startMs) {
        this.startMs = startMs;
    }

    public Integer getEndMs() {
        return endMs;
    }

    public void setEndMs(Integer endMs) {
        this.endMs = endMs;
    }
}
