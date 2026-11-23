package com.manulife.electrical.design;

import com.fasterxml.jackson.databind.ObjectMapper; import com.manulife.electrical.model.*; import org.junit.jupiter.api.Test; import java.util.*; import static org.assertj.core.api.Assertions.*; import static org.mockito.Mockito.*;
class ValidationResolutionServiceTest {
 @Test void shouldRejectResolutionForNonBlockingCode(){
  DesignPersistenceService persistence=mock(DesignPersistenceService.class);DesignRepository designs=mock(DesignRepository.class);DesignRevisionRepository revisions=mock(DesignRevisionRepository.class);ValidationResolutionRepository repo=mock(ValidationResolutionRepository.class);DesignSnapshotService snapshots=new DesignSnapshotService(new ObjectMapper());
  UUID id=UUID.randomUUID();when(persistence.createRevision(eq(id),any())).thenReturn(new RevisionResponse(UUID.randomUUID(),id,1,"P1","req","RULE","RULE_BASED",null,false,new ObjectMapper().createObjectNode(),new ObjectMapper().createObjectNode(),new ObjectMapper().createArrayNode(),true,"a".repeat(64),null,"Zane"));
  DesignRevisionEntity revision=new DesignRevisionEntity(id,1,"req","RULE","RULE_BASED",null,false,"{}","{}","[{\"code\":\"E201\",\"severity\":\"BLOCKING\"}]",true,"a".repeat(64),"Zane");when(revisions.findByDesignIdAndRevisionNumber(id,1)).thenReturn(Optional.of(revision));
  ValidationResolutionService service=new ValidationResolutionService(persistence,designs,revisions,repo,snapshots);
  ResolveIssuesRequest request=new ResolveIssuesRequest("req",RequirementParserMode.RULE,"Zane",List.of(new IssueResolutionRequest("E999",ResolutionStatus.CONFIRMED,"10","kA","calculation",null)));
  assertThatThrownBy(()->service.resolve(id,request)).isInstanceOf(DesignWorkflowException.class).hasMessageContaining("E999");
 }
}
