package com.pulsart.sharelink;

import com.pulsart.account.CurrentUser;
import com.pulsart.commission.CommissionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** The creative's side: create, list and switch off the links of their own commissions. */
@RestController
@RequestMapping("/api/commissions/{commissionId}/share-links")
class ShareLinkController {

    private final ShareLinkRepository links;
    private final CommissionRepository commissions;

    ShareLinkController(ShareLinkRepository links, CommissionRepository commissions) {
        this.links = links;
        this.commissions = commissions;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    NewShareLinkDTO create(@PathVariable Long commissionId, @AuthenticationPrincipal CurrentUser user) {
        requireOwner(commissionId, user);
        String token = ShareToken.generate();
        ShareLink link = links.save(new ShareLink(commissionId, ShareToken.hash(token)));
        return new NewShareLinkDTO(link, token);
    }

    @GetMapping
    List<ShareLinkDTO> listActive(@PathVariable Long commissionId, @AuthenticationPrincipal CurrentUser user) {
        requireOwner(commissionId, user);
        return links.findByCommissionIdAndRevokedAtIsNullOrderByCreatedAtDesc(commissionId).stream()
                .map(ShareLinkDTO::new)
                .toList();
    }

    /** The row stays in the database; only revoked_at is filled in. */
    @DeleteMapping("/{linkId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void revoke(@PathVariable Long commissionId, @PathVariable Long linkId,
                @AuthenticationPrincipal CurrentUser user) {
        requireOwner(commissionId, user);
        ShareLink link = links.findByIdAndCommissionId(linkId, commissionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Link not found"));
        link.revoke();
        links.save(link);
    }

    private void requireOwner(Long commissionId, CurrentUser user) {
        if (commissions.findByIdAndCreativeId(commissionId, user.getId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Commission not found");
        }
    }
}
