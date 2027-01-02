package com.pulsart.comment;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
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

    /** Only for artwork and video. In percent, from the left. */
    @DecimalMin(value = "0", message = "The pin must be inside the picture")
    @DecimalMax(value = "100", message = "The pin must be inside the picture")
    private Double pinX;

    /** In percent, from the top. */
    @DecimalMin(value = "0", message = "The pin must be inside the picture")
    @DecimalMax(value = "100", message = "The pin must be inside the picture")
    private Double pinY;

    /** Optional. Empty means normal. */
    private Comment.Priority priority;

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

    public Double getPinX() {
        return pinX;
    }

    public Double getPinY() {
        return pinY;
    }

    public void setPinX(Double pinX) {
        this.pinX = pinX;
    }

    public void setPinY(Double pinY) {
        this.pinY = pinY;
    }

    public Comment.Priority getPriority() {
        return priority;
    }

    public void setPriority(Comment.Priority priority) {
        this.priority = priority;
    }
}
