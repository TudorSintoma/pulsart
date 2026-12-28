package com.pulsart.commission;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Lookups for a creative always include the owner, so nobody can load another creative's commission.
 * Plain findById is only for clients, after their share link has been checked.
 */
public interface CommissionRepository extends JpaRepository<Commission, Long> {

    List<Commission> findByCreativeIdOrderByCreatedAtDesc(Long creativeId);

    Optional<Commission> findByIdAndCreativeId(Long id, Long creativeId);
}
