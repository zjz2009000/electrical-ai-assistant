package com.manulife.electrical.design;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class ValidationResolutionService {
    private final DesignPersistenceService persistence; private final DesignRepository designs; private final DesignRevisionRepository revisions; private final ValidationResolutionRepository resolutions; private final DesignSnapshotService snapshots;
    public ValidationResolutionService(DesignPersistenceService persistence, DesignRepository designs, DesignRevisionRepository revisions, ValidationResolutionRepository resolutions, DesignSnapshotService snapshots){this.persistence=persistence;this.designs=designs;this.revisions=revisions;this.resolutions=resolutions;this.snapshots=snapshots;}

    public RevisionResponse resolve(UUID designId, ResolveIssuesRequest request){
        RevisionResponse created=persistence.createRevision(designId,new CreateRevisionRequest(request.requirement(),request.parserMode(),request.actor()));
        DesignRevisionEntity revision=revisions.findByDesignIdAndRevisionNumber(designId,created.revisionNumber()).orElseThrow(()->new DesignNotFoundException("设计修订不存在。"));
        Set<String> blockingCodes=blockingCodes(revision);
        Map<String,IssueResolutionRequest> supplied=request.resolutions().stream().collect(Collectors.toMap(r->r.issueCode().trim().toUpperCase(Locale.ROOT),r->r,(a,b)->b));
        for(String code:supplied.keySet()) if(!blockingCodes.contains(code)) throw new DesignWorkflowException("问题代码不是当前修订的BLOCKING项："+code);
        for(IssueResolutionRequest item:supplied.values()) resolutions.save(new ValidationResolutionEntity(designId,created.revisionNumber(),item.issueCode().trim().toUpperCase(Locale.ROOT),item.status(),item.confirmedValue().trim(),trim(item.unit()),item.evidence().trim(),request.actor().trim(),trim(item.comment())));
        Set<String> resolved=resolutions.findAllByDesignIdAndRevisionNumberOrderByIssueCode(designId,created.revisionNumber()).stream().map(ValidationResolutionEntity::getIssueCode).collect(Collectors.toSet());
        if(resolved.containsAll(blockingCodes)){DesignEntity design=designs.findByIdForUpdate(designId).orElseThrow(()->new DesignNotFoundException("设计不存在："+designId));design.transitionTo(DesignStatus.READY_FOR_REVIEW,request.actor().trim());designs.saveAndFlush(design);}
        return persistence.getRevision(designId,created.revisionNumber());
    }
    @Transactional(readOnly=true) public List<ValidationResolutionResponse> list(UUID designId,Integer revisionNumber){return resolutions.findAllByDesignIdAndRevisionNumberOrderByIssueCode(designId,revisionNumber).stream().map(ValidationResolutionResponse::from).toList();}
    private Set<String> blockingCodes(DesignRevisionEntity revision){JsonNode array=snapshots.tree(revision.getValidationIssuesJson());Set<String> result=new LinkedHashSet<>();for(JsonNode issue:array)if("BLOCKING".equals(issue.path("severity").asText()))result.add(issue.path("code").asText().toUpperCase(Locale.ROOT));return result;}
    private String trim(String value){return value==null||value.isBlank()?null:value.trim();}
}
