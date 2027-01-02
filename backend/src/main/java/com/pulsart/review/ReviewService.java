package com.pulsart.review;

import com.pulsart.commission.Commission;
import com.pulsart.commission.CommissionRepository;
import com.pulsart.version.VersionService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Moves a commission between its states. Commission knows which moves are allowed.
 * Every method locks the commission until it is done, so of two clicks at the same moment only one counts.
 * Changes are saved at the end of the transaction.
 */
@Service
class ReviewService {

    private final CommissionRepository commissions;
    private final VersionService versions;

    ReviewService(CommissionRepository commissions, VersionService versions) {
        this.commissions = commissions;
        this.versions = versions;
    }

    @Transactional
    void markReadyForReview(Long commissionId, Long creativeId) {
        Commission commission = commissions.findLockedByIdAndCreativeId(commissionId, creativeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commission not found"));
        if (versions.findLatestNumber(commissionId) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Upload a version first");
        }
        commission.markReadyForReview();
    }

    /** For a client whose share link has already been checked. */
    @Transactional
    void requestChanges(Long commissionId, int versionNumber) {
        findForDecision(commissionId, versionNumber).requestChanges();
    }

    /** For a client whose share link has already been checked. */
    @Transactional
    void approve(Long commissionId, int versionNumber) {
        findForDecision(commissionId, versionNumber).approve();
    }

    /** Nobody should decide about a version they have not seen. */
    private Commission findForDecision(Long commissionId, int versionNumber) {
        Commission commission = commissions.findLockedById(commissionId).orElseThrow();
        if (versions.findLatestNumber(commissionId) != versionNumber) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This is not the latest version. Please reload and try again");
        }
        return commission;
    }
}
