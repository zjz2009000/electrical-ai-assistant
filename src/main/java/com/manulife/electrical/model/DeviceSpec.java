package com.manulife.electrical.model;

import java.util.Map;

public record DeviceSpec(String tag, String type, String function, Map<String, String> parameters) {}
