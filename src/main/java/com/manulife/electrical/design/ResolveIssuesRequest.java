package com.manulife.electrical.design;

import com.manulife.electrical.model.RequirementParserMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ResolveIssuesRequest(
        @NotBlank @Size(max=16000) String requirement,
        RequirementParserMode parserMode,
        @NotBlank @Size(max=100) String actor,
        @NotEmpty List<@Valid IssueResolutionRequest> resolutions
) {}
