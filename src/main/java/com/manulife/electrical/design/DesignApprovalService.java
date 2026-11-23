package com.manulife.electrical.design;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class DesignApprovalService {
    private static final String DEFAULT_ACTOR = "local-user";
    private final DesignRepository designs; private final DesignRevisionRepository revisions; private final DesignApprovalEventRepository events; private final DesignSnapshotService snapshots; private final DesignReleaseService releaseService; private final ValidationResolutionRepository resolutions;
    public DesignApprovalService(DesignRepository designs, DesignRevisionRepository revisions, DesignApprovalEventRepository events, DesignSnapshotService snapshots, DesignReleaseService releaseService, ValidationResolutionRepository resolutions) { this.designs = designs; this.revisions = revisions; this.events = events; this.snapshots = snapshots; this.releaseService = releaseService; this.resolutions = resolutions; }

    public DesignResponse submit(UUID designId, SubmitReviewRequest request) {
        DesignEntity design = locked(designId); verifyVersion(design, request.designVersion());
        if (design.getStatus() != DesignStatus.READY_FOR_REVIEW) throw new DesignWorkflowException("只有READY_FOR_REVIEW设计可以提交审核。");
        DesignRevisionEntity revision = currentRevision(design, request.revisionNumber()); verifyRevision(revision);
        if (containsUnresolvedBlockingIssue(revision)) throw new DesignWorkflowException("存在未解决的BLOCKING校核项，不能提交审核。");
        transition(design, revision, ApprovalAction.SUBMIT_REVIEW, DesignStatus.IN_REVIEW, actor(request.actor()), request.comment());
        return DesignResponse.from(design);
    }

    public DesignResponse approve(UUID designId, ReviewDecisionRequest request) {
        DesignEntity design = locked(designId); verifyVersion(design, request.designVersion());
        if (design.getStatus() != DesignStatus.IN_REVIEW) throw new DesignWorkflowException("只有IN_REVIEW设计可以批准。");
        DesignRevisionEntity revision = currentRevision(design, request.revisionNumber()); verifyRevision(revision);
        if (containsUnresolvedBlockingIssue(revision)) throw new DesignWorkflowException("存在未解决的BLOCKING校核项，不能批准。");
        transition(design, revision, ApprovalAction.APPROVE, DesignStatus.APPROVED, request.reviewer().trim(), request.comment());
        releaseService.registerApproval(design, revision, request.reviewer().trim());
        return DesignResponse.from(design);
    }

    public DesignResponse reject(UUID designId, ReviewDecisionRequest request) {
        DesignEntity design = locked(designId); verifyVersion(design, request.designVersion());
        if (design.getStatus() != DesignStatus.IN_REVIEW) throw new DesignWorkflowException("只有IN_REVIEW设计可以驳回。");
        DesignRevisionEntity revision = currentRevision(design, request.revisionNumber()); verifyRevision(revision);
        transition(design, revision, ApprovalAction.REJECT, DesignStatus.READY_FOR_REVIEW, request.reviewer().trim(), request.comment());
        return DesignResponse.from(design);
    }

    @Transactional(readOnly = true)
    public Page<ApprovalEventResponse> history(UUID designId, Integer page, Integer size) {
        if (!designs.existsById(designId)) throw new DesignNotFoundException("设计不存在：" + designId);
        Integer safePage = page == null || page < 0 ? 0 : page; Integer safeSize = size == null ? 20 : Math.max(1, Math.min(size, 100));
        return events.findAllByDesignId(designId, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "createdAt"))).map(ApprovalEventResponse::from);
    }

    private void transition(DesignEntity design, DesignRevisionEntity revision, ApprovalAction action, DesignStatus target, String actor, String comment) {
        DesignStatus source = design.getStatus(); design.transitionTo(target, actor); designs.saveAndFlush(design);
        events.save(new DesignApprovalEventEntity(design.getId(), revision.getRevisionNumber(), action, source, target, actor, trimToNull(comment), revision.getSnapshotSha256()));
    }

    private DesignEntity locked(UUID id) { return designs.findByIdForUpdate(id).orElseThrow(() -> new DesignNotFoundException("设计不存在：" + id)); }
    private void verifyVersion(DesignEntity design, Long version) { if (!design.getVersion().equals(version)) throw new DesignWorkflowException("设计已被其他操作更新，请刷新后重试。"); }

    private DesignRevisionEntity currentRevision(DesignEntity design, Integer revisionNumber) {
        if (!design.getCurrentRevision().equals(revisionNumber)) throw new DesignWorkflowException("只能审核当前修订P" + design.getCurrentRevision() + "。");
        return revisions.findByDesignIdAndRevisionNumber(design.getId(), revisionNumber).orElseThrow(() -> new DesignNotFoundException("设计修订不存在：P" + revisionNumber));
    }

    private void verifyRevision(DesignRevisionEntity revision) { snapshots.requireValid(revision.getRequirementSpecJson(), revision.getDrawingSpecJson(), revision.getValidationIssuesJson(), revision.getSnapshotSha256()); }

    private Boolean containsUnresolvedBlockingIssue(DesignRevisionEntity revision) {
        JsonNode issues = snapshots.tree(revision.getValidationIssuesJson());
        if (!issues.isArray()) throw new DesignWorkflowException("校核问题快照格式无效。");

        Set<String> resolvedCodes = resolutions.findAllByDesignIdAndRevisionNumberOrderByIssueCode(revision.getDesignId(), revision.getRevisionNumber()).stream()
            .map(ValidationResolutionEntity::getIssueCode)
            .filter(code -> code != null && !code.isBlank())
            .map(code -> code.trim().toUpperCase(Locale.ROOT))
            .collect(Collectors.toSet());

        for (JsonNode issue : issues) {
            if (!"BLOCKING".equalsIgnoreCase(issue.path("severity").asText())) continue;
            String issueCode = issue.path("code").asText("").trim().toUpperCase(Locale.ROOT);
            if (issueCode.isBlank() || !resolvedCodes.contains(issueCode)) return true;
        }
        return false;
    }

    private String actor(String value) { return value == null || value.isBlank() ? DEFAULT_ACTOR : value.trim(); }
    private String trimToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
