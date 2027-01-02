package com.pulsart.version;

import com.pulsart.commission.Commission;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/** Which files a commission accepts, and how big they may be. */
final class FileRules {

    private static final long MB = 1024 * 1024;

    // Content type -> file extension. Some browsers use the older names that start with x-
    private static final Map<String, String> AUDIO = Map.of(
            "audio/wav", "wav",
            "audio/x-wav", "wav",
            "audio/mpeg", "mp3",
            "audio/flac", "flac",
            "audio/x-flac", "flac");
    private static final Map<String, String> VIDEO = Map.of(
            "video/mp4", "mp4");
    private static final Map<String, String> ARTWORK = Map.of(
            "image/png", "png",
            "image/jpeg", "jpg");

    private FileRules() {
    }

    /** Stops with a readable message if the file is not allowed. */
    static void check(Commission.Type type, String contentType, long sizeBytes) {
        if (type == Commission.Type.AUDIO) {
            check(AUDIO, 500 * MB, contentType, sizeBytes, "Audio must be WAV, MP3 or FLAC, up to 500 MB");
        } else if (type == Commission.Type.VIDEO) {
            // Free storage has only 10 GB. This can go up once we pay for more
            check(VIDEO, 500 * MB, contentType, sizeBytes, "Video must be MP4, up to 500 MB");
        } else {
            check(ARTWORK, 50 * MB, contentType, sizeBytes, "Artwork must be PNG or JPEG, up to 50 MB");
        }
    }

    private static void check(Map<String, String> allowed, long maxBytes, String contentType, long sizeBytes,
                              String message) {
        if (!allowed.containsKey(contentType) || sizeBytes > maxBytes) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
    }

    /** The extension for a content type that passed the check. */
    static String extension(String contentType) {
        if (AUDIO.containsKey(contentType)) {
            return AUDIO.get(contentType);
        }
        if (VIDEO.containsKey(contentType)) {
            return VIDEO.get(contentType);
        }
        return ARTWORK.get(contentType);
    }
}
