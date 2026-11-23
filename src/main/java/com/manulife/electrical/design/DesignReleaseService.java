package com.manulife.electrical.design;

import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
@Transactional
public class DesignReleaseService {
    private final DesignRepository designs; private final DesignRevisionRepository revisions; private final DesignReleaseRepository releases; private final DesignSnapshotService snapshots;
    public DesignReleaseService(DesignRepository designs, DesignRevisionRepository revisions, DesignReleaseRepository releases, DesignSnapshotService snapshots) { this.designs=designs; this.revisions=revisions; this.releases=releases; this.snapshots=snapshots; }
    public void registerApproval(DesignEntity design, DesignRevisionEntity revision, String reviewer) {
        for (DesignReleaseEntity active : releases.findAllByDesignIdAndStatus(design.getId(), ReleaseStatus.APPROVED)) {
            if (!active.getRevisionNumber().equals(revision.getRevisionNumber())) active.supersede(revision.getRevisionNumber());
        }
        releases.saveAll(releases.findAllByDesignIdAndStatus(design.getId(), ReleaseStatus.SUPERSEDED));
        if (releases.findByDesignIdAndRevisionNumber(design.getId(), revision.getRevisionNumber()).isEmpty())
            releases.save(new DesignReleaseEntity(design.getId(), revision.getRevisionNumber(), revision.getSnapshotSha256(), reviewer));
    }
    @Transactional(readOnly=true) public Page<DesignReleaseResponse> list(UUID designId,Integer page,Integer size){
        if(!designs.existsById(designId))throw new DesignNotFoundException("设计不存在："+designId);
        int p=page==null||page<0?0:page,s=size==null?20:Math.max(1,Math.min(size,100));
        return releases.findAllByDesignId(designId,PageRequest.of(p,s,Sort.by(Sort.Direction.DESC,"approvedAt"))).map(DesignReleaseResponse::from);
    }
    @Transactional(readOnly=true) public ApprovedSnapshotResponse approvedSnapshot(UUID designId){
        DesignEntity design=designs.findById(designId).orElseThrow(()->new DesignNotFoundException("设计不存在："+designId));
        DesignReleaseEntity release=releases.findAllByDesignIdAndStatus(designId,ReleaseStatus.APPROVED).stream().findFirst().orElseThrow(()->new DesignWorkflowException("当前设计没有可正式签发的批准修订。"));
        DesignRevisionEntity revision=revisions.findByDesignIdAndRevisionNumber(designId,release.getRevisionNumber()).orElseThrow(()->new DesignNotFoundException("批准修订不存在。"));
        snapshots.requireValid(revision.getRequirementSpecJson(),revision.getDrawingSpecJson(),revision.getValidationIssuesJson(),release.getSnapshotSha256());
        return new ApprovedSnapshotResponse(design.getLoadTag()+"-P"+release.getRevisionNumber()+"-APPROVED.dxf",release.getRevisionNumber(),"P"+release.getRevisionNumber(),release.getSnapshotSha256(),release.getApprovedBy(),release.getApprovedAt(),snapshots.tree(revision.getDrawingSpecJson()));
    }
}
