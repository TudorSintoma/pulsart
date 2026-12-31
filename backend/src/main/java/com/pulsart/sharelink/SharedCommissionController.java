package com.pulsart.sharelink;

import com.pulsart.account.Account;
import com.pulsart.account.AccountRepository;
import com.pulsart.commission.Commission;
import com.pulsart.version.SharedVersionDTO;
import com.pulsart.version.VersionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** The client's side. Public: knowing the secret is what gives access, to one commission only. */
@RestController
class SharedCommissionController {

    private final ShareLinkService links;
    private final AccountRepository accounts;
    private final VersionService versions;

    SharedCommissionController(ShareLinkService links, AccountRepository accounts, VersionService versions) {
        this.links = links;
        this.accounts = accounts;
        this.versions = versions;
    }

    @GetMapping("/api/shared/{token}")
    SharedCommissionDTO open(@PathVariable String token) {
        Commission commission = links.findSharedCommission(token);
        // A foreign key guarantees that the account exists
        Account creative = accounts.findById(commission.getCreativeId()).orElseThrow();
        SharedVersionDTO latestVersion = versions.findLatestForClient(commission.getId()).orElse(null);
        return new SharedCommissionDTO(commission, creative, latestVersion);
    }
}
