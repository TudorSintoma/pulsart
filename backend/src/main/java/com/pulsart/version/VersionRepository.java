package com.pulsart.version;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface VersionRepository extends JpaRepository<Version, Long> {

    List<Version> findByCommissionIdOrderByNumberDesc(Long commissionId);

    Optional<Version> findByCommissionIdAndNumber(Long commissionId, int number);

    /** The latest version, or empty before the first upload. */
    Optional<Version> findFirstByCommissionIdOrderByNumberDesc(Long commissionId);
}
