package com.manulife.electrical.design;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DesignReleaseRepository extends JpaRepository<DesignReleaseEntity, UUID> {
    List<DesignReleaseEntity> findAllByDesignIdAndStatus(UUID designId, ReleaseStatus status);
    Optional<DesignReleaseEntity> findByDesignIdAndRevisionNumber(UUID designId, Integer revisionNumber);
    Page<DesignReleaseEntity> findAllByDesignId(UUID designId, Pageable pageable);
}
