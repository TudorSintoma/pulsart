package com.pulsart.version;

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

import java.util.List;

/** The creative's side: the versions of their own commissions. */
@RestController
@RequestMapping("/api/commissions/{commissionId}/versions")
class VersionController {

    private final VersionService versions;

    VersionController(VersionService versions) {
        this.versions = versions;
    }

    @GetMapping
    List<VersionDTO> list(@PathVariable Long commissionId, @AuthenticationPrincipal CurrentUser user) {
        return versions.list(commissionId, user.getId()).stream()
                .map(VersionDTO::new)
                .toList();
    }

    /** Step 1 of an upload: "May I upload this file?" */
    @PostMapping("/upload-url")
    UploadUrlDTO startUpload(@PathVariable Long commissionId, @Valid @RequestBody StartUploadDTO request,
                             @AuthenticationPrincipal CurrentUser user) {
        return versions.startUpload(commissionId, user.getId(), request);
    }

    /** Step 2 of an upload: "I'm finished, please save it." */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    VersionDTO finishUpload(@PathVariable Long commissionId, @Valid @RequestBody FinishUploadDTO request,
                            @AuthenticationPrincipal CurrentUser user) {
        return new VersionDTO(versions.finishUpload(commissionId, user.getId(), request));
    }
}
