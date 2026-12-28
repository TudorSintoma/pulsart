package com.pulsart.sharelink;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface ShareLinkRepository extends JpaRepository<ShareLink, Long> {

    Optional<ShareLink> findByTokenHash(String tokenHash);

    List<ShareLink> findByCommissionIdAndRevokedAtIsNullOrderByCreatedAtDesc(Long commissionId);

    Optional<ShareLink> findByIdAndCommissionId(Long id, Long commissionId);
}
