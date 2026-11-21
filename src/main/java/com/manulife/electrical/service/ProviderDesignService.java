package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.ProviderDesignRequest;
import com.manulife.electrical.model.ProviderDesignResponse;
import com.manulife.electrical.model.RequirementParseResult;
import com.manulife.electrical.model.RequirementParserMode;
import com.manulife.electrical.model.Severity;
import com.manulife.electrical.model.ValidationIssue;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProviderDesignService {

    private final RequirementProviderRouter providerRouter;
    private final RequirementSpecToDrawingService converter;
    private final RuleValidationService validationService;

    public ProviderDesignService(RequirementProviderRouter providerRouter, RequirementSpecToDrawingService converter,
                                 RuleValidationService validationService) {
        this.providerRouter = providerRouter;
        this.converter = converter;
        this.validationService = validationService;
    }

    public ProviderDesignResponse design(ProviderDesignRequest request) {
        RequirementParserMode mode = request.parserMode() == null ? RequirementParserMode.AUTO : request.parserMode();
        RequirementParseResult parsed = providerRouter.parse(request.requirement(), mode);
        DrawingSpec drawing = converter.convert(parsed.requirementSpec());
        List<ValidationIssue> issues = validationService.validate(drawing);
        Boolean renderable = issues.stream().noneMatch(issue -> issue.severity() == Severity.BLOCKING
                && List.of("E000", "E001", "E003", "E005", "E006", "E008", "E201", "E202", "E204", "E205", "E206").contains(issue.code()));
        return new ProviderDesignResponse(parsed.metadata(), parsed.requirementSpec(), drawing, issues, renderable);
    }
}
