package com.manulife.electrical.model;

import java.util.List;

public record DxfEntityDefinition(String type, List<DxfGroupCode> groups) {}
