package com.manulife.electrical.model;

import java.util.Map;

public record DxfInsertDefinition(String blockName, String layer, Double x, Double y, Double rotation, Double scaleX, Double scaleY, Map<String, String> attributes) {}
