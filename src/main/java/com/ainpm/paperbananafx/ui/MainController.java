package com.ainpm.paperbananafx.ui;

import com.ainpm.paperbananafx.agents.Critique;
import com.ainpm.paperbananafx.agents.PreviewFrame;
import com.ainpm.paperbananafx.agents.ScenePlan;
import com.ainpm.paperbananafx.events.AgentStatusUpdate;
import com.ainpm.paperbananafx.events.AppEvent;
import com.ainpm.paperbananafx.events.EventBus;
import com.ainpm.paperbananafx.events.EventType;
import com.ainpm.paperbananafx.export.PdfBundleExporter;
import com.ainpm.paperbananafx.export.PngExporter;
import com.ainpm.paperbananafx.export.SvgLikeExporter;
import com.ainpm.paperbananafx.orchestration.AppConfig;
import com.ainpm.paperbananafx.orchestration.AppConfigLoader;
import com.ainpm.paperbananafx.orchestration.PaperBananaRealtimeService;
import com.ainpm.paperbananafx.orchestration.RuntimeComponentFactory;
import com.ainpm.paperbananafx.orchestration.SessionManager;
import com.ainpm.paperbananafx.orchestration.SessionSettings;
import com.ainpm.paperbananafx.orchestration.SessionState;
import com.ainpm.paperbananafx.speech.SttGateway;
import com.ainpm.paperbananafx.speech.TtsGateway;
import com.ainpm.paperbananafx.storage.SessionPersistenceService;
import com.ainpm.paperbananafx.telemetry.TelemetryService;
import com.ainpm.paperbananafx.telemetry.TelemetrySnapshot;
import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainController {
    private static final int CHART_POINT_LIMIT = 80;
    private static final int WINDOW_SCROLL_STEP = 5;

    @FXML
    private TextArea inputArea;
    @FXML
    private ListView<String> conversationList;
    @FXML
    private Label microphoneStateLabel;
    @FXML
    private CheckBox pttIndicator;
    @FXML
    private ListView<String> uploadList;
    @FXML
    private StackPane previewPane;
    @FXML
    private Rectangle previewRect;
    @FXML
    private Label previewLabel;
    @FXML
    private ListView<String> agentStatusList;
    @FXML
    private ListView<String> timelineList;
    @FXML
    private LineChart<Number, Number> latencyChart;
    @FXML
    private LineChart<Number, Number> confidenceChart;
    @FXML
    private LineChart<Number, Number> critiqueChart;
    @FXML
    private ToggleButton ttsToggle;
    @FXML
    private ToggleButton sttToggle;
    @FXML
    private ToggleButton voiceToVoiceToggle;
    @FXML
    private ToggleButton pushToTalkToggle;
    @FXML
    private Button maximizeWindowButton;

    private final EventBus eventBus = new EventBus();
    private final ObservableList<String> conversations = FXCollections.observableArrayList();
    private final ObservableList<String> uploads = FXCollections.observableArrayList();
    private final ObservableList<String> timeline = FXCollections.observableArrayList();

    private final XYChart.Series<Number, Number> latencySeries = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> confidenceSeries = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> critiqueSeries = new XYChart.Series<>();

    private final Map<String, String> statuses = new LinkedHashMap<>();

    private final PngExporter pngExporter = new PngExporter();
    private final SvgLikeExporter svgLikeExporter = new SvgLikeExporter();
    private final PdfBundleExporter pdfBundleExporter = new PdfBundleExporter();

    private final DateTimeFormatter clock = DateTimeFormatter.ofPattern("HH:mm:ss");

    private AppConfig appConfig;
    private RuntimeComponentFactory runtimeFactory;

    private SessionState currentSession;
    private PaperBananaRealtimeService realtimeService;
    private TelemetryService telemetryService;
    private SessionPersistenceService persistenceService;

    private ScenePlan latestPlan;
    private Critique latestCritique;

    @FXML
    public void initialize() {
        appConfig = AppConfigLoader.load();
        runtimeFactory = new RuntimeComponentFactory(appConfig);

        conversationList.setItems(conversations);
        uploadList.setItems(uploads);
        timelineList.setItems(timeline);

        latencySeries.setName("Latency");
        confidenceSeries.setName("Confidence");
        critiqueSeries.setName("Severity");

        latencyChart.getData().add(latencySeries);
        confidenceChart.getData().add(confidenceSeries);
        critiqueChart.getData().add(critiqueSeries);

        eventBus.subscribe(this::handleEvent);
        refreshAgentStatusList();

        // Keep custom maximize button text in sync with actual stage state.
        previewPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null || !(newScene.getWindow() instanceof Stage stage)) {
                return;
            }
            updateMaximizeButtonText(stage.isMaximized());
            stage.maximizedProperty().addListener((mObs, oldValue, newValue) -> updateMaximizeButtonText(newValue));
        });
    }

    @FXML
    private void onMinimize() {
        Stage stage = resolveStage();
        if (stage != null) {
            stage.setIconified(true);
        }
    }

    @FXML
    private void onToggleMaximize() {
        Stage stage = resolveStage();
        if (stage == null) {
            return;
        }
        boolean maximized = !stage.isMaximized();
        stage.setMaximized(maximized);
        updateMaximizeButtonText(maximized);
    }

    @FXML
    private void onScrollUp() {
        scrollViewportBy(-WINDOW_SCROLL_STEP);
    }

    @FXML
    private void onScrollDown() {
        scrollViewportBy(WINDOW_SCROLL_STEP);
    }

    @FXML
    private void onSend() {
        String input = inputArea.getText() == null ? "" : inputArea.getText().trim();
        if (input.isEmpty()) {
            showInfo("Input Required", "Add a prompt or voice instruction before sending.");
            return;
        }

        onStop();

        SessionSettings settings = new SessionSettings(sttToggle.isSelected(), ttsToggle.isSelected(), voiceToVoiceToggle.isSelected());
        currentSession = SessionManager.create(input, settings);
        latestPlan = null;
        latestCritique = null;

        conversations.add(stamped("User: " + input));
        eventBus.publish(AppEvent.of(EventType.USER_MESSAGE, input, input));

        SttGateway sttGateway = runtimeFactory.createSttGateway(input);
        TtsGateway ttsGateway = runtimeFactory.createTtsGateway();

        realtimeService = new PaperBananaRealtimeService(
                currentSession,
                eventBus,
                sttGateway,
                ttsGateway,
                runtimeFactory.createVisualizerAgent(),
                runtimeFactory.createCriticAgent()
        );
        telemetryService = new TelemetryService(currentSession, eventBus);

        try {
            persistenceService = runtimeFactory.createPersistenceService(currentSession, eventBus);
            persistenceService.start();
        } catch (IOException ex) {
            timeline.add(stamped("Persistence disabled: " + ex.getMessage()));
        }

        realtimeService.start();
        telemetryService.start();

        microphoneStateLabel.setText(sttToggle.isSelected() ? "Mic: listening" : "Mic: STT off");
        pttIndicator.setSelected(pushToTalkToggle.isSelected());
    }

    @FXML
    private void onStop() {
        if (realtimeService != null && realtimeService.isRunning()) {
            realtimeService.cancel();
        }
        if (telemetryService != null && telemetryService.isRunning()) {
            telemetryService.cancel();
        }
        if (currentSession != null && !currentSession.isFinished()) {
            currentSession.markInterrupted();
        }
        if (persistenceService != null) {
            try {
                persistenceService.close();
            } catch (IOException ignored) {
                // Ignore persistence close failure during UI stop.
            }
            persistenceService = null;
        }
        microphoneStateLabel.setText("Mic: Idle");
    }

    @FXML
    private void onClear() {
        onStop();
        inputArea.clear();
        conversations.clear();
        uploads.clear();
        timeline.clear();
        statuses.clear();
        refreshAgentStatusList();
        latencySeries.getData().clear();
        confidenceSeries.getData().clear();
        critiqueSeries.getData().clear();
        previewRect.setFill(Color.web("#334155"));
        previewLabel.setText("Live illustration canvas");
    }

    @FXML
    private void onUpload() {
        Window window = previewPane.getScene() == null ? null : previewPane.getScene().getWindow();
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Upload reference asset");
        File file = chooser.showOpenDialog(window);
        if (file == null) {
            return;
        }
        uploads.add(stamped(file.getName()));
        if (currentSession != null) {
            currentSession.metrics().incrementUploadCount();
        }
        eventBus.publish(AppEvent.of(EventType.UPLOAD_ADDED, "Upload: " + file.getName(), file.getAbsolutePath()));
    }

    @FXML
    private void onSettings() {
        String storagePath = runtimeFactory.config().resolveStorageDir().toString();
        String providerMode = "speech=" + runtimeFactory.config().speechProvider() + ", model=" + runtimeFactory.config().modelProvider();
        showInfo("Settings", "Provider mode: " + providerMode + "\nStorage: " + storagePath + "\nSet PAPERBANANAFX_* environment variables to override app-config.json.");
    }

    @FXML
    private void onExportPng() {
        if (currentSession == null) {
            showInfo("No Session", "Run a session before exporting.");
            return;
        }
        File target = pickSaveFile("Export PNG", "paperbanana-preview.png", "PNG Image", "*.png");
        if (target == null) {
            return;
        }
        try {
            pngExporter.export(previewPane, target);
            timeline.add(stamped("Exported PNG: " + target.getName()));
        } catch (IOException ex) {
            showInfo("Export Failed", ex.getMessage());
        }
    }

    @FXML
    private void onExportSvgLike() {
        if (currentSession == null || latestPlan == null) {
            showInfo("No Plan", "A styled plan is required for SVG-like export.");
            return;
        }
        File target = pickSaveFile("Export SVG-like", "paperbanana-scene.xml", "XML", "*.xml");
        if (target == null) {
            return;
        }
        try {
            svgLikeExporter.export(latestPlan, target);
            timeline.add(stamped("Exported SVG-like: " + target.getName()));
        } catch (IOException ex) {
            showInfo("Export Failed", ex.getMessage());
        }
    }

    @FXML
    private void onExportPdfBundle() {
        if (currentSession == null) {
            showInfo("No Session", "Run a session before exporting.");
            return;
        }
        File target = pickSaveFile("Export PDF Bundle", "paperbanana-pdf-bundle.zip", "Zip Bundle", "*.zip");
        if (target == null) {
            return;
        }
        try {
            pdfBundleExporter.export(currentSession, latestPlan, latestCritique, target);
            timeline.add(stamped("Exported bundle: " + target.getName()));
        } catch (IOException ex) {
            showInfo("Export Failed", ex.getMessage());
        }
    }

    private void handleEvent(AppEvent event) {
        switch (event.type()) {
            case SESSION_STARTED, SESSION_COMPLETED, SESSION_INTERRUPTED -> {
                timeline.add(stamped(event.message()));
                conversations.add(stamped("System: " + event.message()));
            }
            case USER_MESSAGE, CHAT_STREAM, TRANSCRIPT_PARTIAL, ASSISTANT_ACK -> conversations.add(stamped(event.message()));
            case UPLOAD_ADDED, REFERENCES_READY, PLAN_READY, STYLE_READY, CRITIQUE_READY, PREVIEW_READY -> timeline.add(stamped(event.message()));
            case AGENT_STATUS -> {
                AgentStatusUpdate update = (AgentStatusUpdate) event.payload();
                statuses.put(update.agentName(), update.status() + " - " + update.detail());
                refreshAgentStatusList();
            }
            case METRICS_UPDATED -> applyTelemetry((TelemetrySnapshot) event.payload());
        }

        if (event.type() == EventType.PREVIEW_READY && event.payload() instanceof PreviewFrame frame) {
            applyPreview(frame);
        }
        if (event.type() == EventType.PLAN_READY && event.payload() instanceof ScenePlan plan) {
            latestPlan = plan;
        }
        if (event.type() == EventType.CRITIQUE_READY && event.payload() instanceof Critique critique) {
            latestCritique = critique;
        }
    }

    private void applyPreview(PreviewFrame frame) {
        previewRect.setFill(frame.colorTone());
        previewLabel.setText("Draft " + frame.iteration() + "\n" + frame.caption() + "\nconfidence=" + String.format("%.2f", frame.confidence()));

        FadeTransition fade = new FadeTransition(Duration.millis(240), previewPane);
        fade.setFromValue(0.4);
        fade.setToValue(1.0);
        fade.play();

        ScaleTransition scale = new ScaleTransition(Duration.millis(240), previewRect);
        scale.setFromX(0.96);
        scale.setFromY(0.96);
        scale.setToX(1.0);
        scale.setToY(1.0);
        scale.play();
    }

    private void applyTelemetry(TelemetrySnapshot snapshot) {
        int x = (int) snapshot.tick();
        latencySeries.getData().add(new XYChart.Data<>(x, snapshot.latencyMs()));
        confidenceSeries.getData().add(new XYChart.Data<>(x, snapshot.confidence()));
        critiqueSeries.getData().add(new XYChart.Data<>(x, latestCritique == null ? 0.0 : latestCritique.severity()));

        trimSeries(latencySeries);
        trimSeries(confidenceSeries);
        trimSeries(critiqueSeries);
    }

    private void trimSeries(XYChart.Series<Number, Number> series) {
        if (series.getData().size() <= CHART_POINT_LIMIT) {
            return;
        }
        series.getData().removeFirst();
    }

    private void refreshAgentStatusList() {
        ObservableList<String> lines = FXCollections.observableArrayList();
        if (statuses.isEmpty()) {
            lines.add("No agents active");
        } else {
            statuses.forEach((agent, state) -> lines.add(agent + ": " + state));
        }
        agentStatusList.setItems(lines);
    }

    private File pickSaveFile(String title, String initialName, String extensionDescription, String extensionPattern) {
        Window window = previewPane.getScene() == null ? null : previewPane.getScene().getWindow();
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.setInitialFileName(initialName);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(extensionDescription, extensionPattern));
        return chooser.showSaveDialog(window);
    }

    private Stage resolveStage() {
        Window window = previewPane.getScene() == null ? null : previewPane.getScene().getWindow();
        if (window instanceof Stage stage) {
            return stage;
        }
        return null;
    }

    private void updateMaximizeButtonText(boolean isMaximized) {
        if (maximizeWindowButton != null) {
            maximizeWindowButton.setText(isMaximized ? "Restore" : "Maximize");
        }
    }

    private void scrollViewportBy(int delta) {
        scrollListBy(conversationList, delta);
        scrollListBy(timelineList, delta);
        scrollListBy(uploadList, delta);
        scrollListBy(agentStatusList, delta);
    }

    private void scrollListBy(ListView<?> listView, int delta) {
        if (listView == null || listView.getItems().isEmpty()) {
            return;
        }
        int current = listView.getSelectionModel().getSelectedIndex();
        if (current < 0) {
            current = listView.getFocusModel().getFocusedIndex();
        }
        if (current < 0) {
            current = delta > 0 ? 0 : listView.getItems().size() - 1;
        }
        int target = Math.max(0, Math.min(listView.getItems().size() - 1, current + delta));
        listView.scrollTo(target);
        listView.getSelectionModel().clearAndSelect(target);
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private String stamped(String text) {
        return "[" + LocalTime.now().format(clock) + "] " + text;
    }
}