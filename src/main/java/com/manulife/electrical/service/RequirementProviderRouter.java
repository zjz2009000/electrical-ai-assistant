package com.manulife.electrical.service;

import com.manulife.electrical.model.RequirementParseMetadata;
import com.manulife.electrical.model.RequirementParseResult;
import com.manulife.electrical.model.RequirementParserMode;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RequirementProviderRouter {

    private final RuleBasedRequirementProvider ruleBasedRequirementProvider;
    private final OpenAiCompatibleRequirementProvider aiProvider;

    public RequirementProviderRouter(RuleBasedRequirementProvider ruleBasedRequirementProvider, OpenAiCompatibleRequirementProvider aiProvider) {
        this.ruleBasedRequirementProvider = ruleBasedRequirementProvider;
        this.aiProvider = aiProvider;
    }

    public RequirementParseResult parse(String requirement, RequirementParserMode mode) {
        RequirementParserMode effectiveMode = mode == null ? RequirementParserMode.AUTO : mode;
        return switch (effectiveMode) {
            case RULE -> ruleBasedRequirementProvider.parse(requirement);
            case AI -> aiProvider.parse(requirement);
            case AUTO -> parseAuto(requirement);
        };
    }

    private RequirementParseResult parseAuto(String requirement) {
        if (!aiProvider.isAvailable()) return ruleBasedRequirementProvider.parse(requirement);
        try {
            return aiProvider.parse(requirement);
        } catch (RuntimeException ex) {
            RequirementParseResult fallback = ruleBasedRequirementProvider.parse(requirement);
            List<String> warnings = new ArrayList<>(fallback.metadata().warnings());
            warnings.add("AI解析失败，已回退到规则解析器。");
            return new RequirementParseResult(fallback.requirementSpec(), new RequirementParseMetadata(
                    fallback.metadata().provider(), fallback.metadata().model(), true, List.copyOf(warnings)));
        }
    }
}
