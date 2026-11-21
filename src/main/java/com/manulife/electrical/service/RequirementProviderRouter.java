package com.manulife.electrical.service;

import com.manulife.electrical.model.RequirementParseResult;
import com.manulife.electrical.model.RequirementParserMode;
import org.springframework.stereotype.Service;

@Service
public class RequirementProviderRouter {

    private final RuleBasedRequirementProvider ruleBasedRequirementProvider;

    public RequirementProviderRouter(RuleBasedRequirementProvider ruleBasedRequirementProvider) {
        this.ruleBasedRequirementProvider = ruleBasedRequirementProvider;
    }

    public RequirementParseResult parse(String requirement, RequirementParserMode mode) {
        RequirementParserMode effectiveMode = mode == null ? RequirementParserMode.AUTO : mode;
        return switch (effectiveMode) {
            case AUTO, RULE -> ruleBasedRequirementProvider.parse(requirement);
            case AI -> throw new IllegalStateException("AI Provider尚未配置。请使用AUTO或RULE模式。");
        };
    }
}
