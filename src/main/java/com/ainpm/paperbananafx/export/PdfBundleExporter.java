package com.ainpm.paperbananafx.export;

import com.ainpm.paperbananafx.agents.Critique;
import com.ainpm.paperbananafx.agents.ScenePlan;
import com.ainpm.paperbananafx.orchestration.SessionState;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class PdfBundleExporter {
    public File export(SessionState session, ScenePlan plan, Critique critique, File outputFile) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(outputFile))) {
            zip.putNextEntry(new ZipEntry("README.txt"));
            String readme = "PaperBananaFX bundle placeholder for PDF pipeline\n"
                    + "session=" + session.sessionId() + "\n"
                    + "plan=" + (plan == null ? "n/a" : plan.title()) + "\n"
                    + "critique=" + (critique == null ? "n/a" : critique.notes()) + "\n";
            zip.write(readme.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return outputFile;
    }
}
