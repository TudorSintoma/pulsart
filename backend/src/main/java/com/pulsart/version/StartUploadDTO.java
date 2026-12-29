package com.pulsart.version;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** What the browser sends before an upload. It reads both values from the chosen file. */
public class StartUploadDTO {

    @NotBlank(message = "File type is required")
    private String contentType;

    @NotNull(message = "File size is required")
    @Positive(message = "The file is empty")
    private Long sizeBytes;

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(Long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }
}
