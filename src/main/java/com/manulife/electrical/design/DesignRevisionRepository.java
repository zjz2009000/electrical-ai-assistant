package com.manulife.electrical.design;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface DesignRevisionRepository extends JpaRepository<DesignRevisionEntity, UUID> {
    Page<DesignRevisionEntity> findAllByDesignId(UUID designId, Pageable pageable);
    Optional<DesignRevisionEntity> findByDesignIdAndRevisionNumber(UUID designId, Integer revisionNumber);
}
