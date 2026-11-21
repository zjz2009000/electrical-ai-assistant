package com.manulife.electrical.service;

import com.manulife.electrical.model.RequirementParseResult;

public interface RequirementProvider {

    RequirementParseResult parse(String requirement);
}
