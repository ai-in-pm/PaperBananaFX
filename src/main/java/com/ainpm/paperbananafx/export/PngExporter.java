package com.ainpm.paperbananafx.export;

import javafx.embed.swing.SwingFXUtils;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;

import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;

public class PngExporter {
    public File export(StackPane previewPane, File outputFile) throws IOException {
        WritableImage image = previewPane.snapshot(new SnapshotParameters(), null);
        ImageIO.write(SwingFXUtils.fromFXImage(image, null), "png", outputFile);
        return outputFile;
    }
}
