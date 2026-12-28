package com.pulsart.sharelink;

import com.pulsart.account.Account;
import com.pulsart.account.AccountRepository;
import com.pulsart.commission.Commission;
import com.pulsart.commission.CommissionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** The client's side. Public: knowing the secret is what gives access, to one commission only. */
@RestController
class SharedCommissionController {

    /** Only what a client needs to see, so no ids and no email address. */
    record SharedCommissionResponse(String title, String clientName, String creativeName, Commission.Type type,
                                    Commission.Status status, int revisionsIncluded) {
    }

    private final ShareLinkRepository links;
    private final CommissionRepository commissions;
    private final AccountRepository accounts;

    SharedCommissionController(ShareLinkRepository links, CommissionRepository commissions,
                               AccountRepository accounts) {
        this.links = links;
        this.commissions = commissions;
        this.accounts = accounts;
    }

    /** Wrong and switched-off links get the same answer, so guessing reveals nothing. */
    @GetMapping("/api/shared/{token}")
    SharedCommissionResponse open(@PathVariable String token) {
        ShareLink link = links.findByTokenHash(ShareToken.hash(token))
                .filter(ShareLink::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "This link is not available"));
        // Foreign keys guarantee that both exist
        Commission commission = commissions.findById(link.getCommissionId()).orElseThrow();
        Account creative = accounts.findById(commission.getCreativeId()).orElseThrow();
        return new SharedCommissionResponse(commission.getTitle(), commission.getClientName(),
                creative.getDisplayName(), commission.getType(), commission.getStatus(),
                commission.getRevisionsIncluded());
    }
}
