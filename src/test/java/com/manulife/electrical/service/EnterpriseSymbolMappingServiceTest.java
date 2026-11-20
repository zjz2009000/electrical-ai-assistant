package com.manulife.electrical.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.manulife.electrical.model.EnterpriseSymbolMapping;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class EnterpriseSymbolMappingServiceTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void shouldPersistReloadAndDeleteMapping() throws Exception {
        Path file = temporaryDirectory.resolve("symbol-mappings.json");
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        EnterpriseSymbolMappingService service = new EnterpriseSymbolMappingService(mapper, new SymbolLibraryService(), file.toString());
        service.load();
        EnterpriseSymbolMapping saved = service.save("IEC_QF_3P", "MCCB_3P", "enterprise.dxf");
        assertThat(saved.enterpriseBlockName()).isEqualTo("MCCB_3P");
        assertThat(service.resolveBlockName("IEC_QF_3P", "QF_3P")).isEqualTo("MCCB_3P");

        EnterpriseSymbolMappingService reloaded = new EnterpriseSymbolMappingService(mapper, new SymbolLibraryService(), file.toString());
        reloaded.load();
        assertThat(reloaded.get("IEC_QF_3P").sourceFile()).isEqualTo("enterprise.dxf");
        reloaded.delete("IEC_QF_3P");
        assertThat(reloaded.findAll()).isEmpty();
    }
}
