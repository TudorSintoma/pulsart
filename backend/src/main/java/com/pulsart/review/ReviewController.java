package com.pulsart.review;

import com.pulsart.account.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The creative's side: asking the client to review. */
@RestController
class ReviewController {

    private final ReviewService reviews;

    ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @PostMapping("/api/commissions/{commissionId}/ready-for-review")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markReadyForReview(@PathVariable Long commissionId, @AuthenticationPrincipal CurrentUser user) {
        reviews.markReadyForReview(commissionId, user.getId());
    }
}
