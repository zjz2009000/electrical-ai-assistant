package com.manulife.electrical.design;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DesignSnapshotServiceTest {

    private final DesignSnapshotService service = new DesignSnapshotService(new ObjectMapper());

    @Test
    void shouldProduceStableSha256AndDetectChangedSnapshot() {
        String requirement = "{\"loadTag\":\"F-901\",\"ratedPowerKw\":22}";
        String drawing = "{\"drawingNumber\":\"ELEC-F-901-001\"}";
        String issues = "[]";
        String first = service.sha256(requirement, drawing, issues);
        String second = service.sha256(requirement, drawing, issues);
        String changed = service.sha256(requirement.replace("22", "30"), drawing, issues);
        assertThat(first).hasSize(64).isEqualTo(second).isNotEqualTo(changed);
    }
}
