package com.manulife.electrical.project;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@Transactional
public class ProjectService {

    private static final String DEFAULT_ACTOR = "local-user";
    private final ProjectRepository repository;

    public ProjectService(ProjectRepository repository) { this.repository = repository; }

    public ProjectResponse create(CreateProjectRequest request) {
        String code = normalizeCode(request.projectCode());
        if (repository.existsByProjectCodeIgnoreCase(code)) throw new DuplicateProjectCodeException("项目代码已存在：" + code);
        try {
            return ProjectResponse.from(repository.saveAndFlush(new ProjectEntity(code, request.projectName().trim(),
                    trimToNull(request.location()), request.voltageStandardV(), actor(request.actor()))));
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateProjectCodeException("项目代码已存在：" + code);
        }
    }

    @Transactional(readOnly = true)
    public ProjectResponse get(UUID id) { return ProjectResponse.from(find(id)); }

    @Transactional(readOnly = true)
    public Page<ProjectResponse> list(ProjectStatus status, Integer page, Integer size) {
        Integer safePage = page == null || page < 0 ? 0 : page;
        Integer safeSize = size == null ? 20 : Math.max(1, Math.min(size, 100));
        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "updatedAt"));
        Page<ProjectEntity> result = status == null ? repository.findAll(pageable) : repository.findAllByStatus(status, pageable);
        return result.map(ProjectResponse::from);
    }

    public ProjectResponse update(UUID id, UpdateProjectRequest request) {
        ProjectEntity entity = find(id);
        if (!entity.getVersion().equals(request.version())) throw new ProjectVersionConflictException("项目已被其他操作更新，请刷新后重试。");
        entity.update(request.projectName().trim(), trimToNull(request.location()), request.voltageStandardV(), actor(request.actor()));
        return ProjectResponse.from(repository.saveAndFlush(entity));
    }

    public ProjectResponse archive(UUID id, Long version, String actor) {
        ProjectEntity entity = find(id);
        if (!entity.getVersion().equals(version)) throw new ProjectVersionConflictException("项目已被其他操作更新，请刷新后重试。");
        entity.archive(actor(actor));
        return ProjectResponse.from(repository.saveAndFlush(entity));
    }

    private ProjectEntity find(UUID id) { return repository.findById(id).orElseThrow(() -> new ProjectNotFoundException("项目不存在：" + id)); }
    private String normalizeCode(String value) { return value.trim().toUpperCase(Locale.ROOT); }
    private String actor(String value) { return value == null || value.isBlank() ? DEFAULT_ACTOR : value.trim(); }
    private String trimToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
