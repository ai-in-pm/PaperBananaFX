package com.ainpm.paperbananafx.agents;

import java.util.List;

public class ChatAgent {
    public List<String> stream(String message) {
        return List.of(
                "I am retrieving references and drafting the figure plan.",
                "Planner is composing scene graph candidates.",
                "Critic loop will refine drafts until accepted."
        );
    }
}
