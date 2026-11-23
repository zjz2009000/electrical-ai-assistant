package com.manulife.electrical.design;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ValidationResolutionRepository extends JpaRepository<ValidationResolutionEntity, UUID> {
    List<ValidationResolutionEntity> findAllByDesignIdAndRevisionNumberOrderByIssueCode(UUID designId, Integer revisionNumber);
}
