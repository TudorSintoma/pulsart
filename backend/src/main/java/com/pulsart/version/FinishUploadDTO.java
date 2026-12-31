package com.pulsart.version;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** What the browser sends after an upload. The size is missing on purpose: we ask the storage. */
public class FinishUploadDTO {

    @NotBlank(message = "File key is required")
    @Size(max = 200, message = "File key is too long")
    private String fileKey;

    @NotBlank(message = "File name is required")
    @Size(max = 255, message = "File name can have at most 255 characters")
    private String fileName;

    @NotBlank(message = "File type is required")
    private String contentType;

    /** Optional. Every number must be from 0 to 100. */
    @Size(max = 1000, message = "The waveform is too long")
    private List<@NotNull(message = "The waveform is not valid")
                 @Min(value = 0, message = "The waveform is not valid")
                 @Max(value = 100, message = "The waveform is not valid") Integer> waveform;

    public String getFileKey() {
        return fileKey;
    }

    public void setFileKey(String fileKey) {
        this.fileKey = fileKey;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public List<Integer> getWaveform() {
        return waveform;
    }

    public void setWaveform(List<Integer> waveform) {
        this.waveform = waveform;
    }
}
