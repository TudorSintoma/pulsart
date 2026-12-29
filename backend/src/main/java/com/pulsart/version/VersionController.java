package com.pulsart.version;

import com.pulsart.account.CurrentUser;
import com.pulsart.commission.CommissionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** The creative's side: the versions of their own commissions. */
@RestController
@RequestMapping("/api/commissions/{commissionId}/versions")
class VersionController {

    private final VersionRepository versions;
    private final CommissionRepository commissions;

    VersionController(VersionRepository versions, CommissionRepository commissions) {
        this.versions = versions;
        this.commissions = commissions;
    }

    /** Newest first. */
    @GetMapping
    List<VersionDTO> list(@PathVariable Long commissionId, @AuthenticationPrincipal CurrentUser user) {
        requireOwner(commissionId, user);
        return versions.findByCommissionIdOrderByNumberDesc(commissionId).stream()
                .map(VersionDTO::new)
                .toList();
    }

    private void requireOwner(Long commissionId, CurrentUser user) {
        if (commissions.findByIdAndCreativeId(commissionId, user.getId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Commission not found");
        }
    }
}
