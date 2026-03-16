package com.ainpm.paperbananafx.export;

import com.ainpm.paperbananafx.agents.ScenePlan;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class SvgLikeExporter {
    public File export(ScenePlan plan, File outputFile) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("<paperbanana-scene title=\"").append(escape(plan.title())).append("\" style=\"")
                .append(escape(plan.styleGuide())).append("\">\n");
        for (String node : plan.nodes()) {
            sb.append("  <node>").append(escape(node)).append("</node>\n");
        }
        sb.append("</paperbanana-scene>\n");
        Files.writeString(outputFile.toPath(), sb.toString(), StandardCharsets.UTF_8);
        return outputFile;
    }

    private String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
