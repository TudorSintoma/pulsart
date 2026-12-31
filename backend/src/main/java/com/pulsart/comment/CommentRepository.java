package com.pulsart.comment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface CommentRepository extends JpaRepository<Comment, Long> {

    /** In time order. Comments on the same moment keep the order in which they were written. */
    List<Comment> findByVersionIdOrderByStartMsAscIdAsc(Long versionId);
}
