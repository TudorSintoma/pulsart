package com.pulsart.commission;

import com.pulsart.commission.Commission.Status;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommissionTests {

    private final Commission commission = new Commission(1L, "Mix", "The Band", Commission.Type.AUDIO, 3);

    @Test
    void changesCanBeRequestedUntilTheClientApproves() {
        assertEquals(Status.IN_PROGRESS, commission.getStatus());

        commission.markReadyForReview();
        assertEquals(Status.IN_REVIEW, commission.getStatus());

        commission.requestChanges();
        assertEquals(Status.IN_PROGRESS, commission.getStatus());

        commission.markReadyForReview();
        commission.approve();
        assertEquals(Status.APPROVED, commission.getStatus());
    }

    @Test
    void onlyRequestingChangesUsesARevision() {
        commission.markReadyForReview();
        assertEquals(0, commission.getRevisionsUsed());

        commission.requestChanges();
        assertEquals(1, commission.getRevisionsUsed());

        // Refused, so it does not count
        assertRefused(commission::requestChanges, Status.IN_PROGRESS);
        assertEquals(1, commission.getRevisionsUsed());
    }

    @Test
    void theClientCannotDecideBeforeTheReview() {
        assertRefused(commission::requestChanges, Status.IN_PROGRESS);
        assertRefused(commission::approve, Status.IN_PROGRESS);
    }

    @Test
    void aReviewCannotStartTwice() {
        commission.markReadyForReview();

        assertRefused(commission::markReadyForReview, Status.IN_REVIEW);
    }

    @Test
    void approvedIsFinal() {
        commission.markReadyForReview();
        commission.approve();

        assertRefused(commission::markReadyForReview, Status.APPROVED);
        assertRefused(commission::requestChanges, Status.APPROVED);
        assertRefused(commission::approve, Status.APPROVED);
    }

    private void assertRefused(Executable move, Status unchanged) {
        ResponseStatusException e = assertThrows(ResponseStatusException.class, move);
        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
        assertEquals(unchanged, commission.getStatus());
    }
}
