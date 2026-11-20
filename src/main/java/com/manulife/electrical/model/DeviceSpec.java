package com.manulife.electrical.model; import java.util.Map; public record DeviceSpec(String tag, String symbolId, String type, String function, Map<String,String> attributes) {}
