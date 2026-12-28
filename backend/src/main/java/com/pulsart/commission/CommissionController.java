package com.pulsart.commission;

import com.pulsart.account.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/commissions")
class CommissionController {

    record CreateRequest(
            @NotBlank(message = "Title is required")
            @Size(max = 150, message = "Title can have at most 150 characters")
            String title,

            @NotBlank(message = "Client name is required")
            @Size(max = 100, message = "Client name can have at most 100 characters")
            String clientName,

            @NotNull(message = "Type is required")
            Commission.Type type,

            @NotNull(message = "Number of revisions is required")
            @Min(value = 0, message = "Revisions cannot be negative")
            @Max(value = 50, message = "Revisions can be at most 50")
            Integer revisionsIncluded) {
    }

    record CommissionResponse(Long id, String title, String clientName, Commission.Type type,
                              Commission.Status status, int revisionsIncluded, Instant createdAt) {
        static CommissionResponse from(Commission c) {
            return new CommissionResponse(c.getId(), c.getTitle(), c.getClientName(), c.getType(),
                    c.getStatus(), c.getRevisionsIncluded(), c.getCreatedAt());
        }
    }

    private final CommissionRepository commissions;

    CommissionController(CommissionRepository commissions) {
        this.commissions = commissions;
    }

    @GetMapping
    List<CommissionResponse> list(@AuthenticationPrincipal CurrentUser user) {
        return commissions.findByCreativeIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(CommissionResponse::from)
                .toList();
    }

    /** Someone else's commission answers 404, so ids do not reveal what exists. */
    @GetMapping("/{id}")
    CommissionResponse get(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        return commissions.findByIdAndCreativeId(id, user.getId())
                .map(CommissionResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commission not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CommissionResponse create(@Valid @RequestBody CreateRequest request, @AuthenticationPrincipal CurrentUser user) {
        Commission commission = new Commission(user.getId(), request.title().strip(), request.clientName().strip(),
                request.type(), request.revisionsIncluded());
        return CommissionResponse.from(commissions.save(commission));
    }
}
