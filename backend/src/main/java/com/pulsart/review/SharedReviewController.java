package com.pulsart.review;

import com.pulsart.sharelink.ShareLinkService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The client's side. Public: the secret in the link gives access.
 * The version number is in the address, so nobody approves a newer version by accident.
 */
@RestController
@RequestMapping("/api/shared/{token}/versions/{number}")
class SharedReviewController {

    private final ShareLinkService links;
    private final ReviewService reviews;

    SharedReviewController(ShareLinkService links, ReviewService reviews) {
        this.links = links;
        this.reviews = reviews;
    }

    @PostMapping("/request-changes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void requestChanges(@PathVariable String token, @PathVariable int number) {
        reviews.requestChanges(links.findSharedCommission(token).getId(), number);
    }

    @PostMapping("/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void approve(@PathVariable String token, @PathVariable int number) {
        reviews.approve(links.findSharedCommission(token).getId(), number);
    }
}
