package com.manulife.electrical.design;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface DesignApprovalEventRepository extends JpaRepository<DesignApprovalEventEntity, UUID> {
    Page<DesignApprovalEventEntity> findAllByDesignId(UUID designId, Pageable pageable);
}
