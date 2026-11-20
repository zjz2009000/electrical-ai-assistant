package com.manulife.electrical.service;

import com.manulife.electrical.model.DeviceSpec;
import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.NetSpec;
import com.manulife.electrical.model.SymbolDefinition;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CircuitTopologyService {

    private final SymbolLibraryService symbolLibraryService;

    public CircuitTopologyService(SymbolLibraryService symbolLibraryService) {
        this.symbolLibraryService = symbolLibraryService;
    }

    public Boolean hasPath(DrawingSpec spec, String start, String target) {
        Map<String, Set<String>> graph = buildGraph(spec);
        if (!graph.containsKey(start) || !graph.containsKey(target)) return false;
        ArrayDeque<String> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty()) {
            String current = queue.removeFirst();
            if (target.equals(current)) return true;
            for (String next : graph.getOrDefault(current, Set.of())) {
                if (visited.add(next)) queue.addLast(next);
            }
        }
        return false;
    }

    public List<String> findDanglingRequiredTerminals(DrawingSpec spec) {
        Set<String> connected = new HashSet<>();
        for (NetSpec net : spec.nets()) connected.addAll(net.terminals());
        List<String> dangling = new ArrayList<>();
        for (DeviceSpec device : spec.devices()) {
            SymbolDefinition symbol = symbolLibraryService.get(device.symbolId());
            if (!requiresAllTerminals(device.type())) continue;
            for (String terminal : symbol.terminals()) {
                String reference = device.tag() + "." + terminal;
                if (!connected.contains(reference)) dangling.add(reference);
            }
        }
        return List.copyOf(dangling);
    }

    public Map<String, Set<String>> buildGraph(DrawingSpec spec) {
        Map<String, Set<String>> graph = new HashMap<>();
        for (NetSpec net : spec.nets()) connectAll(graph, net.terminals());
        for (DeviceSpec device : spec.devices()) addInternalEdges(graph, device);
        return graph;
    }

    private void connectAll(Map<String, Set<String>> graph, List<String> terminals) {
        for (String left : terminals) {
            graph.computeIfAbsent(left, ignored -> new HashSet<>());
            for (String right : terminals) {
                if (!left.equals(right)) connect(graph, left, right);
            }
        }
    }

    private void addInternalEdges(Map<String, Set<String>> graph, DeviceSpec device) {
        SymbolDefinition symbol = symbolLibraryService.get(device.symbolId());
        List<String> terminals = symbol.terminals();
        if (terminals.size() == 2) {
            connectTerminals(graph, device, terminals.get(0), terminals.get(1));
            return;
        }
        if ("SELECTOR".equals(device.type())) {
            connectTerminals(graph, device, "C", "L");
            connectTerminals(graph, device, "C", "R");
            return;
        }
        if ("VFD".equals(device.type())) {
            connectTerminals(graph, device, "RO_RUN_COM", "RO_RUN_NO");
            connectTerminals(graph, device, "RO_FAULT_COM", "RO_FAULT_NO");
            return;
        }
        if ("ANALOG_ISOLATOR".equals(device.type())) {
            connectTerminals(graph, device, "IN+", "OUT+");
            connectTerminals(graph, device, "IN-", "OUT-");
        }
    }

    private void connectTerminals(Map<String, Set<String>> graph, DeviceSpec device, String left, String right) {
        connect(graph, device.tag() + "." + left, device.tag() + "." + right);
    }

    private void connect(Map<String, Set<String>> graph, String left, String right) {
        graph.computeIfAbsent(left, ignored -> new HashSet<>()).add(right);
        graph.computeIfAbsent(right, ignored -> new HashSet<>()).add(left);
    }

    private Boolean requiresAllTerminals(String type) {
        return Set.of("MCCB", "CONTACTOR_MAIN", "OVERLOAD_MAIN", "MOTOR", "CONTACTOR_COIL", "RELAY_COIL", "OVERLOAD_NC", "OVERLOAD_NO", "DCS_DI", "DCS_DO", "DCS_AO").contains(type);
    }
}
