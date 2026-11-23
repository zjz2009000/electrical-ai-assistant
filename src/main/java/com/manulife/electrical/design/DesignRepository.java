package com.manulife.electrical.design;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface DesignRepository extends JpaRepository<DesignEntity, UUID> {
    Page<DesignEntity> findAllByProjectId(UUID projectId, Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select d from DesignEntity d where d.id = :id")
    Optional<DesignEntity> findByIdForUpdate(@Param("id") UUID id);
}
