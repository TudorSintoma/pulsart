package com.pulsart.commission;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

/**
 * Lookups for a creative always include the owner, so nobody can load another creative's commission.
 * findById and findLockedById are only for clients, after their share link has been checked.
 */
public interface CommissionRepository extends JpaRepository<Commission, Long> {

    List<Commission> findByCreativeIdOrderByCreatedAtDesc(Long creativeId);

    Optional<Commission> findByIdAndCreativeId(Long id, Long creativeId);

    /** Locked means that others who want to lock it wait until this transaction is done. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Commission> findLockedByIdAndCreativeId(Long id, Long creativeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Commission> findLockedById(Long id);
}
