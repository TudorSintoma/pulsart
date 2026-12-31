package com.pulsart.commission;

import com.pulsart.account.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/commissions")
class CommissionController {

    private final CommissionRepository commissions;

    CommissionController(CommissionRepository commissions) {
        this.commissions = commissions;
    }

    @GetMapping
    List<CommissionDTO> list(@AuthenticationPrincipal CurrentUser user) {
        return commissions.findByCreativeIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(CommissionDTO::new)
                .toList();
    }

    /** Someone else's commission answers 404, so ids do not reveal what exists. */
    @GetMapping("/{id}")
    CommissionDTO get(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        return commissions.findByIdAndCreativeId(id, user.getId())
                .map(CommissionDTO::new)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commission not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CommissionDTO create(@Valid @RequestBody CreateCommissionDTO request,
                         @AuthenticationPrincipal CurrentUser user) {
        Commission commission = new Commission(user.getId(), request.getTitle().strip(),
                request.getClientName().strip(), request.getType(), request.getRevisionsIncluded());
        return new CommissionDTO(commissions.save(commission));
    }
}
