package com.pulsart.comment;

import com.pulsart.commission.Commission;
import com.pulsart.commission.CommissionRepository;
import com.pulsart.limit.RateLimiter;
import com.pulsart.sharelink.ShareLinkService;
import com.pulsart.sharelink.ShareToken;
import com.pulsart.version.Version;
import com.pulsart.version.VersionService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Every method first checks who is asking, and only then touches the comments. */
@Service
class CommentService {

    private final CommentRepository comments;
    private final CommissionRepository commissions;
    private final ShareLinkService shareLinks;
    private final VersionService versions;
    private final RateLimiter commentsPerLink;

    CommentService(CommentRepository comments, CommissionRepository commissions,
                   ShareLinkService shareLinks, VersionService versions, RateLimiter commentsPerLink) {
        this.comments = comments;
        this.commissions = commissions;
        this.shareLinks = shareLinks;
        this.versions = versions;
        this.commentsPerLink = commentsPerLink;
    }

    List<CommentDTO> listForCreative(Long commissionId, int versionNumber, Long creativeId) {
        Commission commission = commissions.findByIdAndCreativeId(commissionId, creativeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commission not found"));
        return list(commission, versionNumber);
    }

    List<CommentDTO> listForClient(String token, int versionNumber) {
        return list(shareLinks.findSharedCommission(token), versionNumber);
    }

    CommentDTO addFromClient(String token, int versionNumber, CreateCommentDTO request) {
        Commission commission = shareLinks.findSharedCommission(token);
        Version version = versions.findVersion(commission.getId(), versionNumber);
        checkTime(commission.getType(), request.getStartMs(), request.getEndMs());
        checkPin(commission.getType(), request.getPinX(), request.getPinY());

        // Only comments that would be saved count. By hash, because we never keep the secret itself
        commentsPerLink.use(ShareToken.hash(token));

        Comment.Priority priority = request.getPriority() == null ? Comment.Priority.NORMAL : request.getPriority();
        Comment comment = new Comment(version.getId(), request.getAuthorName().strip(), request.getText().strip(),
                request.getStartMs(), request.getEndMs(), request.getPinX(), request.getPinY(), priority);
        return new CommentDTO(comments.save(comment));
    }

    private List<CommentDTO> list(Commission commission, int versionNumber) {
        Version version = versions.findVersion(commission.getId(), versionNumber);
        return comments.findByVersionIdOrderByStartMsAscIdAsc(version.getId()).stream()
                .map(CommentDTO::new)
                .toList();
    }

    /** Audio and video need a time, artwork cannot have one. */
    private static void checkTime(Commission.Type type, Integer startMs, Integer endMs) {
        if (type == Commission.Type.ARTWORK) {
            if (startMs != null || endMs != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Artwork has no time");
            }
            return;
        }
        if (startMs == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a moment for your comment");
        }
        if (endMs != null && endMs <= startMs) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The end must be after the start");
        }
    }

    /** A pin is optional, but audio has no picture to put it on. */
    private static void checkPin(Commission.Type type, Double pinX, Double pinY) {
        if ((pinX == null) != (pinY == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The pin is not complete");
        }
        if (pinX != null && type == Commission.Type.AUDIO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Audio cannot have a pin");
        }
    }
}
