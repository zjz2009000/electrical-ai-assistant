package com.manulife.electrical.project;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Entity
@Table(name = "projects")
public class ProjectEntity {

    private static final ZoneId HONG_KONG = ZoneId.of("Asia/Hong_Kong");

    @Id
    private UUID id;

    @Column(name = "project_code", nullable = false, unique = true, length = 64)
    private String projectCode;

    @Column(name = "project_name", nullable = false, length = 200)
    private String projectName;

    @Column(length = 200)
    private String location;

    @Column(name = "voltage_standard_v")
    private Integer voltageStandardV;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProjectStatus status;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "created_by", nullable = false, length = 100)
    private String createdBy;

    @Column(name = "updated_by", nullable = false, length = 100)
    private String updatedBy;

    protected ProjectEntity() {}

    public ProjectEntity(String projectCode, String projectName, String location, Integer voltageStandardV, String actor) {
        this.id = UUID.randomUUID();
        this.projectCode = projectCode;
        this.projectName = projectName;
        this.location = location;
        this.voltageStandardV = voltageStandardV;
        this.status = ProjectStatus.ACTIVE;
        this.createdBy = actor;
        this.updatedBy = actor;
    }

    @PrePersist
    void prePersist() {
        OffsetDateTime now = OffsetDateTime.now(HONG_KONG);
        if (id == null) id = UUID.randomUUID();
        if (status == null) status = ProjectStatus.ACTIVE;
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() { updatedAt = OffsetDateTime.now(HONG_KONG); }

    public void update(String projectName, String location, Integer voltageStandardV, String actor) {
        this.projectName = projectName;
        this.location = location;
        this.voltageStandardV = voltageStandardV;
        this.updatedBy = actor;
    }

    public void archive(String actor) { status = ProjectStatus.ARCHIVED; updatedBy = actor; }

    public UUID getId() { return id; }
    public String getProjectCode() { return projectCode; }
    public String getProjectName() { return projectName; }
    public String getLocation() { return location; }
    public Integer getVoltageStandardV() { return voltageStandardV; }
    public ProjectStatus getStatus() { return status; }
    public Long getVersion() { return version; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public String getCreatedBy() { return createdBy; }
    public String getUpdatedBy() { return updatedBy; }
}
