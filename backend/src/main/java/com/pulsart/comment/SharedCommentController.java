package com.pulsart.comment;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The client's side. Public: the secret in the link gives access.
 * The version number is in the address, so a comment written about v1 never lands on a newer v2.
 */
@RestController
@RequestMapping("/api/shared/{token}/versions/{number}/comments")
class SharedCommentController {

    private final CommentService comments;

    SharedCommentController(CommentService comments) {
        this.comments = comments;
    }

    @GetMapping
    List<CommentDTO> list(@PathVariable String token, @PathVariable int number) {
        return comments.listForClient(token, number);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CommentDTO add(@PathVariable String token, @PathVariable int number,
                   @Valid @RequestBody CreateCommentDTO request) {
        return comments.addFromClient(token, number, request);
    }
}
