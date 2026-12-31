package com.pulsart.sharelink;

import com.pulsart.commission.Commission;
import com.pulsart.commission.CommissionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** The one place that decides whether a client's link gives access. */
@Service
public class ShareLinkService {

    private final ShareLinkRepository links;
    private final CommissionRepository commissions;

    ShareLinkService(ShareLinkRepository links, CommissionRepository commissions) {
        this.links = links;
        this.commissions = commissions;
    }

    /** Wrong and switched-off links get the same answer, so guessing reveals nothing. */
    public Commission findSharedCommission(String token) {
        ShareLink link = links.findByTokenHash(ShareToken.hash(token))
                .filter(ShareLink::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "This link is not available"));
        // A foreign key guarantees that it exists
        return commissions.findById(link.getCommissionId()).orElseThrow();
    }
}
