package com.pulsart.comment;

import com.pulsart.account.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The creative's side: reading the feedback on their own versions. */
@RestController
class CommentController {

    private final CommentService comments;

    CommentController(CommentService comments) {
        this.comments = comments;
    }

    @GetMapping("/api/commissions/{commissionId}/versions/{number}/comments")
    List<CommentDTO> list(@PathVariable Long commissionId, @PathVariable int number,
                          @AuthenticationPrincipal CurrentUser user) {
        return comments.listForCreative(commissionId, number, user.getId());
    }
}
