package com.ainpm.paperbananafx.agents;

import java.util.List;

public class RetrieverAgent {
    public List<String> rankByStructureThenTopic(String context) {
        return List.of(
                "Figure design principles for method diagrams",
                "Color-blind-safe academic palette",
                "Flow consistency checklist",
                "Caption alignment and visual hierarchy"
        );
    }
}
