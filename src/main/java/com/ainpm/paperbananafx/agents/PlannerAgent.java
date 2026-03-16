package com.ainpm.paperbananafx.agents;

import java.util.ArrayList;
import java.util.List;

public class PlannerAgent {
    public ScenePlan buildSceneGraph(String context, List<String> references) {
        List<String> nodes = new ArrayList<>();
        nodes.add("Input assets and assumptions");
        nodes.add("Pipeline core stages");
        nodes.add("Evaluation and confidence strip");
        nodes.add("Export surface and annotations");
        return new ScenePlan("PaperBanana Live Plan", nodes, "Base");
    }

    public ScenePlan reviseFromCritique(ScenePlan oldPlan, Critique critique) {
        List<String> revised = new ArrayList<>(oldPlan.nodes());
        revised.add("Revision note: " + critique.notes());
        return new ScenePlan(oldPlan.title(), revised, oldPlan.styleGuide());
    }
}
