package com.manulife.electrical.design;

import com.fasterxml.jackson.databind.ObjectMapper; import org.junit.jupiter.api.Test; import org.mockito.Mockito; import java.util.*;
import static org.assertj.core.api.Assertions.assertThat; import static org.mockito.Mockito.*;
class DesignReleaseServiceTest {
 @Test void shouldSupersedeOldReleaseAndCreateNewRelease(){
  DesignRepository designs=mock(DesignRepository.class); DesignRevisionRepository revisions=mock(DesignRevisionRepository.class); DesignReleaseRepository releases=mock(DesignReleaseRepository.class);
  DesignReleaseService service=new DesignReleaseService(designs,revisions,releases,new DesignSnapshotService(new ObjectMapper()));
  UUID designId=UUID.randomUUID(); DesignEntity design=new DesignEntity(UUID.randomUUID(),"Test","Zane");
  // Obtain generated id from entity and use simple revisions.
  DesignReleaseEntity old=new DesignReleaseEntity(design.getId(),0,"a".repeat(64),"Reviewer A");
  DesignRevisionEntity revision=new DesignRevisionEntity(design.getId(),1,"req","RULE","RULE_BASED",null,false,"{}","{}","[]",true,"b".repeat(64),"Zane");
  when(releases.findAllByDesignIdAndStatus(design.getId(),ReleaseStatus.APPROVED)).thenReturn(List.of(old),List.of());
  when(releases.findAllByDesignIdAndStatus(design.getId(),ReleaseStatus.SUPERSEDED)).thenReturn(List.of(old));
  when(releases.findByDesignIdAndRevisionNumber(design.getId(),1)).thenReturn(Optional.empty());
  service.registerApproval(design,revision,"Reviewer B");
  assertThat(old.getStatus()).isEqualTo(ReleaseStatus.SUPERSEDED); assertThat(old.getSupersededByRevision()).isEqualTo(1); verify(releases).save(any(DesignReleaseEntity.class));
 }
}
