package com.ainpm.paperbananafx.agents;

import java.util.ArrayList;
import java.util.List;

public class StylistAgent {
    public ScenePlan applyAcademicStyleGuide(ScenePlan plan, List<String> references) {
        List<String> nodes = new ArrayList<>(plan.nodes());
        nodes.add("Applied style from refs: " + references.getFirst());
        return new ScenePlan(plan.title(), nodes, "Academic-Contrast-v1");
    }
}
