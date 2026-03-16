package com.ainpm.paperbananafx.agents;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlannerCriticSmokeTest {
    @Test
    void plannerAndCriticProduceUsableArtifacts() {
        PlannerAgent planner = new PlannerAgent();
        StylistAgent stylist = new StylistAgent();
        VisualizerAgent visualizer = new VisualizerAgent();
        CriticAgent critic = new CriticAgent();

        ScenePlan base = planner.buildSceneGraph("context", List.of("ref"));
        ScenePlan styled = stylist.applyAcademicStyleGuide(base, List.of("ref"));
        PreviewFrame preview = visualizer.render(styled, null, 1);
        Critique critique = critic.evaluate("context", styled, preview);

        assertNotNull(styled);
        assertFalse(styled.nodes().isEmpty());
        assertNotNull(preview);
        assertTrue(critique.severity() >= 0.0);
    }
}
