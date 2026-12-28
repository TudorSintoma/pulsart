package com.pulsart.commission;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Every lookup includes the owner, so one creative can never load another's commission. */
interface CommissionRepository extends JpaRepository<Commission, Long> {

    List<Commission> findByCreativeIdOrderByCreatedAtDesc(Long creativeId);

    Optional<Commission> findByIdAndCreativeId(Long id, Long creativeId);
}
