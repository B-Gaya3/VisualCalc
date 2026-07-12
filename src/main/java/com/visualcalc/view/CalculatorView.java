package com.visualcalc.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * CalculatorView is the VIEW in MVC. Its only job is to BUILD and LAYOUT
 * JavaFX nodes. It never computes a result and never parses an expression.
 *
 * Every interactive node is exposed through a getter so the Controller can
 * attach behavior from the outside. The View also exposes showGraphPanel()
 * — that's still just layout (attach/detach a pane), not logic, so it
 * stays here rather than in the Controller.
 *
 * Visual language: soft neutral background, white "cards" with a subtle
 * drop shadow for each panel, one accent color (indigo) used consistently
 * for primary actions instead of scattering many bright colors.
 */
public class CalculatorView {

    private static final String ACCENT = "#6366F1";
    private static final String ACCENT_DARK = "#4F46E5";
    private static final String BG_LIGHT = "#F1F1F6";
    private static final String BG_DARK = "#17181C";
    private static final String CARD_LIGHT = "#FFFFFF";
    private static final String CARD_DARK = "#24262E";
    private static final String TEXT_LIGHT = "#1E1F24";
    private static final String TEXT_DARK = "#F3F3F7";

    private final BorderPane root = new BorderPane();

    private final TextField expressionField = new TextField();
    private final Label errorLabel = new Label();
    private final Label resultLabel = new Label("0");
    private final ListView<String> historyList = new ListView<>();
    private final Canvas graphCanvas = new Canvas(340, 260);
    private final Label graphSolutionLabel = new Label("");
    private final TextField graphInputField = new TextField();
    private final Button plotButton = new Button("Plot");
    private final Button zoomInButton = new Button("+");
    private final Button zoomOutButton = new Button("−");
    private final ToggleButton themeToggle = new ToggleButton("🌙 Dark");
    private final ToggleButton viewGraphToggle = new ToggleButton("📈 View Graph");

    private final Label headerTitle = new Label("VisualCalc");
    private final Label headerSubtitle = new Label("Scientific Calculator & Polynomial Graph Visualizer");
    private final Label graphTitle = new Label("Polynomial Graph");
    private final Label historyTitle = new Label("History");

    private final VBox calculatorCard;
    private final VBox graphAndHistoryCard;

    // Keypad buttons are stored in a map so the Controller can attach one
    // handler per label without the View needing to know what each does.
    private final Map<String, Button> keypadButtons = new LinkedHashMap<>();

    private boolean darkMode = false;

    public CalculatorView() {
        calculatorCard = buildCalculatorPane();
        graphAndHistoryCard = buildGraphAndHistoryPane();

        root.setTop(buildHeader());
        root.setCenter(calculatorCard);
        // Graph/history panel starts DETACHED — the app opens calculator-only.
        // CalculatorController attaches it via showGraphPanel(true) when the
        // user clicks "View Graph".
        root.setPadding(new Insets(16));
        applyLightTheme();
    }

    private HBox buildHeader() {
        ImageView icon = buildAppLogo();

        headerTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        headerSubtitle.setFont(Font.font("Segoe UI", 12));

        VBox titleBlock = new VBox(1, headerTitle, headerSubtitle);
        HBox titleRow = new HBox(10, icon, titleBlock);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        styleGhostToggle(viewGraphToggle, TEXT_LIGHT, "#D5D7E0");
        styleGhostToggle(themeToggle, TEXT_LIGHT, "#D5D7E0");
        HBox actions = new HBox(8, viewGraphToggle, themeToggle);
        actions.setAlignment(Pos.CENTER_RIGHT);

        HBox header = new HBox(titleRow, actions);
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(titleRow, Priority.ALWAYS);
        header.setPadding(new Insets(0, 0, 16, 0));
        return header;
    }

    /**
     * Loads {@code /images/logo.png} from the classpath. Replace that file to
     * swap the logo without changing any code.
     */
    private ImageView buildAppLogo() {
        ImageView logo = new ImageView();
        var resource = getClass().getResource("/images/logo.png");
        if (resource != null) {
            logo.setImage(new Image(resource.toExternalForm(), true));
        }
        logo.setFitWidth(40);
        logo.setFitHeight(40);
        logo.setPreserveRatio(true);
        return logo;
    }

    private VBox buildCalculatorPane() {
        expressionField.setPromptText("Enter expression, e.g. 2+3*4");
        expressionField.setFont(Font.font("Segoe UI", 18));
        expressionField.setPrefHeight(46);
        expressionField.setStyle(fieldStyle(CARD_LIGHT, TEXT_LIGHT));

        errorLabel.setFont(Font.font("Segoe UI", 13));
        errorLabel.setWrapText(true);
        errorLabel.setAlignment(Pos.CENTER_LEFT);
        errorLabel.setMaxWidth(Double.MAX_VALUE);
        errorLabel.setStyle("-fx-text-fill: #E53935;");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        resultLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 30));
        resultLabel.setAlignment(Pos.CENTER_RIGHT);
        resultLabel.setMaxWidth(Double.MAX_VALUE);
        resultLabel.setPadding(new Insets(4, 6, 8, 6));

        GridPane keypad = buildKeypad();

        VBox box = new VBox(12, expressionField, errorLabel, resultLabel, keypad);
        box.setPadding(new Insets(18));
        box.setPrefWidth(336);
        applyCardShadow(box);
        return box;
    }

    /**
     * Builds the numeric/operator keypad as a 7x4 grid. Every button is
     * stored in keypadButtons keyed by its label, so the Controller can do:
     *   view.getKeypadButtons().get("=").setOnAction(...)
     * without this class knowing anything about what "=" should do.
     */
    private GridPane buildKeypad() {
        String[][] layout = {
            {"MC", "MR", "M+", "M-"},
            {"C", "⌫", "%", "/"},
            {"7", "8", "9", "*"},
            {"4", "5", "6", "-"},
            {"1", "2", "3", "+"},
            {"0", ".", "√", "^"},
            {"(", ")", "!", "="}
        };

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);

        for (int row = 0; row < layout.length; row++) {
            for (int col = 0; col < layout[row].length; col++) {
                String label = layout[row][col];
                Button button = new Button(label);
                button.setPrefSize(68, 48);
                button.setFont(Font.font("Segoe UI", FontWeight.MEDIUM, 15));
                styleKeypadButton(button, label);
                keypadButtons.put(label, button);
                grid.add(button, col, row);
            }
        }
        return grid;
    }

    private void styleKeypadButton(Button button, String label) {
        String radius = "-fx-background-radius: 12;";
        String cursor = "-fx-cursor: hand;";
        String weight = "-fx-font-weight: 600;";
        String color = switch (label) {
            case "=" -> "-fx-background-color: " + ACCENT + "; -fx-text-fill: white;";
            case "C", "⌫" -> "-fx-background-color: #F04C4C; -fx-text-fill: white;";
            case "/", "*", "-", "+", "^", "√", "%", "!" ->
                "-fx-background-color: #FFA94D; -fx-text-fill: white;";
            case "MC", "MR", "M+", "M-" -> "-fx-background-color: #7C8798; -fx-text-fill: white;";
            default -> "-fx-background-color: #F0F1F5; -fx-text-fill: " + TEXT_LIGHT + ";";
        };
        String fullStyle = radius + cursor + weight + color;
        button.setStyle(fullStyle);
        // Subtle press/hover feedback — no external CSS file needed.
        button.setOnMouseEntered(e -> button.setStyle(fullStyle + "-fx-opacity: 0.85;"));
        button.setOnMouseExited(e -> button.setStyle(fullStyle));
        button.setOnMousePressed(e -> button.setStyle(fullStyle + "-fx-scale-x: 0.95; -fx-scale-y: 0.95;"));
        button.setOnMouseReleased(e -> button.setStyle(fullStyle));
    }

    private void styleGhostToggle(ToggleButton button, String textColor, String borderColor) {
        String style = "-fx-background-color: transparent; -fx-border-color: " + borderColor + "; "
            + "-fx-border-radius: 20; -fx-background-radius: 20; -fx-padding: 6 14; "
            + "-fx-cursor: hand; -fx-font-size: 12; -fx-text-fill: " + textColor + ";";
        button.setStyle(style);
    }

    private VBox buildGraphAndHistoryPane() {
        graphTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));

        graphInputField.setPromptText("e.g. x^2, 2*sin(y), 9x+8y=90");
        graphInputField.setStyle(fieldStyle(CARD_LIGHT, TEXT_LIGHT));
        graphInputField.setPrefWidth(170);
        graphInputField.setPrefHeight(38);

        stylePillButton(plotButton, ACCENT);
        stylePillButton(zoomOutButton, "#7C8798");
        stylePillButton(zoomInButton, "#7C8798");
        zoomInButton.setPrefWidth(38);
        zoomOutButton.setPrefWidth(38);

        HBox graphControls = new HBox(6, graphInputField, plotButton, zoomOutButton, zoomInButton);
        graphControls.setAlignment(Pos.CENTER_LEFT);

        graphCanvas.setStyle("-fx-background-color: #FAFAFC; -fx-border-color: #E4E5EC; -fx-border-radius: 10; -fx-border-width: 1;");

        graphSolutionLabel.setFont(Font.font("Segoe UI", 12));
        graphSolutionLabel.setStyle("-fx-text-fill: #4CAF50; -fx-wrap-text: true;");
        graphSolutionLabel.setMaxWidth(340);

        historyTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        historyList.setPrefHeight(150);
        historyList.setStyle("-fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #E4E5EC;");

        VBox box = new VBox(12, graphTitle, graphControls, graphCanvas, graphSolutionLabel, historyTitle, historyList);
        box.setPadding(new Insets(18));
        box.setPrefWidth(370);
        applyCardShadow(box);
        return box;
    }

    private void stylePillButton(Button button, String bgColor) {
        button.setStyle("-fx-background-color: " + bgColor + "; -fx-text-fill: white; "
            + "-fx-background-radius: 8; -fx-cursor: hand; -fx-font-weight: 600;");
    }

    private String fieldStyle(String bg, String text) {
        return "-fx-background-color: " + bg + "; -fx-text-fill: " + text + "; "
            + "-fx-background-radius: 10; -fx-border-radius: 10; -fx-border-color: #E4E5EC; -fx-padding: 6 12;";
    }

    private void applyCardShadow(Region card) {
        card.setStyle(card.getStyle() + "-fx-background-radius: 16; -fx-border-radius: 16;");
        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.rgb(20, 20, 40, 0.10));
        shadow.setRadius(18);
        shadow.setOffsetY(4);
        card.setEffect(shadow);
    }

    /**
     * Attaches or detaches the graph/history card from the layout. This is
     * what lets the app open calculator-only and "grow" into a wider window
     * only when the user asks to see the graph. CalculatorController calls
     * this from the View Graph toggle's handler and resizes the Stage to
     * match right afterward.
     */
    public void showGraphPanel(boolean show) {
        root.setRight(show ? graphAndHistoryCard : null);
    }

    // ---------- Theme switching (pure styling, no logic) ----------

    public void applyLightTheme() {
        darkMode = false;
        root.setStyle("-fx-background-color: " + BG_LIGHT + ";");
        calculatorCard.setStyle(cardBaseStyle(CARD_LIGHT) + "-fx-background-radius: 16;");
        graphAndHistoryCard.setStyle(cardBaseStyle(CARD_LIGHT) + "-fx-background-radius: 16;");
        errorLabel.setStyle("-fx-text-fill: #E53935;");
        resultLabel.setStyle("-fx-text-fill: " + TEXT_LIGHT + ";");
        expressionField.setStyle(fieldStyle(BG_LIGHT, TEXT_LIGHT));
        graphInputField.setStyle(fieldStyle(BG_LIGHT, TEXT_LIGHT));
        graphSolutionLabel.setStyle("-fx-text-fill: #4CAF50; -fx-wrap-text: true;");
        headerTitle.setStyle("-fx-text-fill: " + TEXT_LIGHT + ";");
        headerSubtitle.setStyle("-fx-text-fill: #8A8D98;");
        graphTitle.setStyle("-fx-text-fill: " + TEXT_LIGHT + ";");
        historyTitle.setStyle("-fx-text-fill: " + TEXT_LIGHT + ";");
        styleGhostToggle(viewGraphToggle, TEXT_LIGHT, "#D5D7E0");
        styleGhostToggle(themeToggle, TEXT_LIGHT, "#D5D7E0");
    }

    public void applyDarkTheme() {
        darkMode = true;
        root.setStyle("-fx-background-color: " + BG_DARK + ";");
        calculatorCard.setStyle(cardBaseStyle(CARD_DARK) + "-fx-background-radius: 16;");
        graphAndHistoryCard.setStyle(cardBaseStyle(CARD_DARK) + "-fx-background-radius: 16;");
        errorLabel.setStyle("-fx-text-fill: #EF5350;");
        resultLabel.setStyle("-fx-text-fill: " + TEXT_DARK + ";");
        expressionField.setStyle(fieldStyle(CARD_DARK, TEXT_DARK));
        graphInputField.setStyle(fieldStyle(CARD_DARK, TEXT_DARK));
        graphSolutionLabel.setStyle("-fx-text-fill: #66BB6A; -fx-wrap-text: true;");
        headerTitle.setStyle("-fx-text-fill: " + TEXT_DARK + ";");
        headerSubtitle.setStyle("-fx-text-fill: #9CA3AF;");
        graphTitle.setStyle("-fx-text-fill: " + TEXT_DARK + ";");
        historyTitle.setStyle("-fx-text-fill: " + TEXT_DARK + ";");
        styleGhostToggle(viewGraphToggle, TEXT_DARK, "#4B5563");
        styleGhostToggle(themeToggle, TEXT_DARK, "#4B5563");
    }

    private String cardBaseStyle(String bg) {
        return "-fx-background-color: " + bg + "; -fx-padding: 18;";
    }

    // ---------- Getters exposing nodes to the Controller ----------

    public BorderPane getRoot() {
        return root;
    }

    public TextField getExpressionField() {
        return expressionField;
    }

    public void showResult(String text) {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        resultLabel.setVisible(true);
        resultLabel.setManaged(true);
        resultLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 30));
        resultLabel.setStyle("-fx-text-fill: " + (darkMode ? TEXT_DARK : TEXT_LIGHT) + ";");
        resultLabel.setText(text);
    }

    public void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
        resultLabel.setVisible(false);
        resultLabel.setManaged(false);
    }

    public Label getResultLabel() {
        return resultLabel;
    }

    public ListView<String> getHistoryList() {
        return historyList;
    }

    public Canvas getGraphCanvas() {
        return graphCanvas;
    }

    public Label getGraphSolutionLabel() {
        return graphSolutionLabel;
    }

    public TextField getGraphInputField() {
        return graphInputField;
    }

    public Button getPlotButton() {
        return plotButton;
    }

    public Button getZoomInButton() {
        return zoomInButton;
    }

    public Button getZoomOutButton() {
        return zoomOutButton;
    }

    public ToggleButton getThemeToggle() {
        return themeToggle;
    }

    public ToggleButton getViewGraphToggle() {
        return viewGraphToggle;
    }

    public Map<String, Button> getKeypadButtons() {
        return keypadButtons;
    }
}
