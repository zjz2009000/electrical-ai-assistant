package com.manulife.electrical.design;

import com.manulife.electrical.model.ProviderDesignRequest;
import com.manulife.electrical.model.ProviderDesignResponse;
import com.manulife.electrical.model.RequirementParserMode;
import com.manulife.electrical.model.Severity;
import com.manulife.electrical.project.*;
import com.manulife.electrical.service.ProviderDesignService;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service @Transactional
public class DesignPersistenceService {
    private static final String DEFAULT_ACTOR = "local-user";
    private final ProjectRepository projects; private final DesignRepository designs; private final DesignRevisionRepository revisions; private final ProviderDesignService generator; private final DesignSnapshotService snapshots;
    public DesignPersistenceService(ProjectRepository projects, DesignRepository designs, DesignRevisionRepository revisions, ProviderDesignService generator, DesignSnapshotService snapshots) { this.projects = projects; this.designs = designs; this.revisions = revisions; this.generator = generator; this.snapshots = snapshots; }
    public RevisionResponse createDesign(UUID projectId, CreateDesignRequest request) {
        ProjectEntity project = project(projectId); ensureActive(project); String actor = actor(request.actor());
        DesignEntity design = designs.saveAndFlush(new DesignEntity(projectId, request.title().trim(), actor));
        return createRevisionInternal(design, request.requirement(), request.parserMode(), actor);
    }
    public RevisionResponse createRevision(UUID designId, CreateRevisionRequest request) {
        DesignEntity design = designs.findByIdForUpdate(designId).orElseThrow(() -> new DesignNotFoundException("设计不存在：" + designId));
        ensureActive(project(design.getProjectId())); return createRevisionInternal(design, request.requirement(), request.parserMode(), actor(request.actor()));
    }
    private RevisionResponse createRevisionInternal(DesignEntity design, String requirement, RequirementParserMode mode, String actor) {
        RequirementParserMode effectiveMode = mode == null ? RequirementParserMode.AUTO : mode;
        ProviderDesignResponse generated = generator.design(new ProviderDesignRequest(requirement, effectiveMode));
        Integer number = design.getCurrentRevision() + 1;
        String req = snapshots.json(generated.requirementSpec()); String drawing = snapshots.json(generated.spec()); String issues = snapshots.json(generated.validationIssues());
        String hash = snapshots.sha256(req, drawing, issues);
        DesignRevisionEntity revision = revisions.save(new DesignRevisionEntity(design.getId(), number, requirement, effectiveMode.name(), generated.parserMetadata().provider().name(), generated.parserMetadata().model(), generated.parserMetadata().fallbackUsed(), req, drawing, issues, generated.renderable(), hash, actor));
        Boolean blocked = generated.validationIssues().stream().anyMatch(issue -> issue.severity() == Severity.BLOCKING);
        design.applyRevision(number, generated.spec().loadTag(), blocked, actor); designs.save(design);
        return response(revision);
    }
    @Transactional(readOnly = true) public DesignResponse getDesign(UUID id) { return DesignResponse.from(designs.findById(id).orElseThrow(() -> new DesignNotFoundException("设计不存在：" + id))); }
    @Transactional(readOnly = true) public Page<DesignResponse> listDesigns(UUID projectId, Integer page, Integer size) { project(projectId); return designs.findAllByProjectId(projectId, page(page, size)).map(DesignResponse::from); }
    @Transactional(readOnly = true) public Page<RevisionResponse> listRevisions(UUID designId, Integer page, Integer size) { if (!designs.existsById(designId)) throw new DesignNotFoundException("设计不存在：" + designId); return revisions.findAllByDesignId(designId, PageRequest.of(safePage(page), safeSize(size), Sort.by(Sort.Direction.DESC, "revisionNumber"))).map(this::response); }
    @Transactional(readOnly = true) public RevisionResponse getRevision(UUID designId, Integer number) { return response(revisions.findByDesignIdAndRevisionNumber(designId, number).orElseThrow(() -> new DesignNotFoundException("设计修订不存在：P" + number))); }
    private RevisionResponse response(DesignRevisionEntity e) { snapshots.requireValid(e.getRequirementSpecJson(), e.getDrawingSpecJson(), e.getValidationIssuesJson(), e.getSnapshotSha256()); return new RevisionResponse(e.getId(), e.getDesignId(), e.getRevisionNumber(), "P" + e.getRevisionNumber(), e.getRequirementText(), e.getParserMode(), e.getParserProvider(), e.getParserModel(), e.getFallbackUsed(), snapshots.tree(e.getRequirementSpecJson()), snapshots.tree(e.getDrawingSpecJson()), snapshots.tree(e.getValidationIssuesJson()), e.getRenderable(), e.getSnapshotSha256(), e.getCreatedAt(), e.getCreatedBy()); }
    private ProjectEntity project(UUID id) { return projects.findById(id).orElseThrow(() -> new ProjectNotFoundException("项目不存在：" + id)); }
    private void ensureActive(ProjectEntity p) { if (p.getStatus() == ProjectStatus.ARCHIVED) throw new ProjectArchivedException("归档项目不能新增设计或修订。"); }
    private PageRequest page(Integer page, Integer size) { return PageRequest.of(safePage(page), safeSize(size), Sort.by(Sort.Direction.DESC, "updatedAt")); }
    private Integer safePage(Integer value) { return value == null || value < 0 ? 0 : value; } private Integer safeSize(Integer value) { return value == null ? 20 : Math.max(1, Math.min(value, 100)); }
    private String actor(String value) { return value == null || value.isBlank() ? DEFAULT_ACTOR : value.trim(); }
}
