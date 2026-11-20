package com.manulife.electrical.model;

public record DxfLayerDefinition(String name, Integer colorIndex, String lineType, Boolean frozen, Boolean locked) {}
