package com.pulsart.version;

/** Permission to upload one file, and the key to mention when it is finished. */
public class UploadUrlDTO {

    private final String uploadUrl;
    private final String fileKey;

    public UploadUrlDTO(String uploadUrl, String fileKey) {
        this.uploadUrl = uploadUrl;
        this.fileKey = fileKey;
    }

    public String getUploadUrl() {
        return uploadUrl;
    }

    public String getFileKey() {
        return fileKey;
    }
}
