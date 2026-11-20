package com.manulife.electrical.model;

import java.util.List;

public record NetSpec(String netNumber, String circuitType, List<String> terminals) {}
