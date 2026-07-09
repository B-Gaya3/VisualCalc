package com.visualcalc.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * CalculatorView is the VIEW in MVC. Its only job is to BUILD and LAYOUT
 * JavaFX nodes. It never computes a result and never parses an expression.
 *
 * Every interactive node (buttons, text field, canvas...) is exposed
 * through a getter so that CalculatorController can attach event handlers
 * from the outside. This keeps the View "dumb" and reusable — you could
 * swap the Controller's logic entirely without touching this file.
 */
public class CalculatorView {

    private final BorderPane root = new BorderPane();

    private final TextField expressionField = new TextField();
    private final Label resultLabel = new Label("0");
    private final ListView<String> historyList = new ListView<>();
    private final Canvas graphCanvas = new Canvas(360, 300);
    private final TextField graphInputField = new TextField();
    private final Button plotButton = new Button("Plot");
    private final Button zoomInButton = new Button("+");
    private final Button zoomOutButton = new Button("-");
    private final ToggleButton themeToggle = new ToggleButton("Dark Mode");

    // Keypad buttons are stored in a map so the Controller can attach one
    // handler per label without the View needing to know what each does.
    private final Map<String, Button> keypadButtons = new LinkedHashMap<>();

    public CalculatorView() {
        root.setTop(buildHeader());
        root.setCenter(buildCalculatorPane());
        root.setRight(buildGraphAndHistoryPane());
        root.setPadding(new Insets(12));
        applyLightTheme();
    }

    private VBox buildHeader() {
        Label title = new Label("VisualCalc");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 26));

        Label subtitle = new Label("Scientific Calculator & Polynomial Graph Visualizer");
        subtitle.setFont(Font.font("Segoe UI", 13));
        subtitle.setStyle("-fx-text-fill: gray;");

        HBox headerRow = new HBox(20, new VBox(2, title, subtitle), themeToggle);
        headerRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(headerRow.getChildren().get(0), Priority.ALWAYS);

        VBox header = new VBox(headerRow);
        header.setPadding(new Insets(0, 0, 12, 0));
        return header;
    }

    private VBox buildCalculatorPane() {
        expressionField.setPromptText("Enter expression, e.g. 2+3*4");
        expressionField.setFont(Font.font(18));
        expressionField.setPrefHeight(42);

        resultLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        resultLabel.setAlignment(Pos.CENTER_RIGHT);
        resultLabel.setMaxWidth(Double.MAX_VALUE);

        GridPane keypad = buildKeypad();

        VBox box = new VBox(10, expressionField, resultLabel, keypad);
        box.setPadding(new Insets(10));
        box.setPrefWidth(340);
        return box;
    }

    /**
     * Builds the numeric/operator keypad as a 5x4 grid. Every button is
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
                button.setPrefSize(70, 46);
                button.setFont(Font.font(15));
                styleButton(button, label);
                keypadButtons.put(label, button);
                grid.add(button, col, row);
            }
        }
        return grid;
    }

    private void styleButton(Button button, String label) {
        String base = "-fx-background-radius: 10; -fx-cursor: hand; -fx-font-weight: bold;";
        String color = switch (label) {
            case "=" -> "-fx-background-color: #4CAF50; -fx-text-fill: white;";
            case "C", "⌫" -> "-fx-background-color: #E53935; -fx-text-fill: white;";
            case "/", "*", "-", "+", "^", "√", "%", "!" -> "-fx-background-color: #FF9800; -fx-text-fill: white;";
            case "MC", "MR", "M+", "M-" -> "-fx-background-color: #607D8B; -fx-text-fill: white;";
            default -> "-fx-background-color: #EEEEEE;";
        };
        button.setStyle(base + color);
        // Simple hover effect: fade slightly on mouse enter, restore on exit.
        button.setOnMouseEntered(e -> button.setOpacity(0.8));
        button.setOnMouseExited(e -> button.setOpacity(1.0));
    }

    private VBox buildGraphAndHistoryPane() {
        Label graphTitle = new Label("Polynomial Graph");
        graphTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));

        graphInputField.setPromptText("e.g. x^2  or  2*x+5");
        HBox graphControls = new HBox(6, graphInputField, plotButton, zoomOutButton, zoomInButton);
        graphInputField.setPrefWidth(180);

        graphCanvas.setStyle("-fx-border-color: lightgray; -fx-border-width: 1;");

        Label historyTitle = new Label("History");
        historyTitle.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        historyList.setPrefHeight(160);

        VBox box = new VBox(10, graphTitle, graphControls, graphCanvas, historyTitle, historyList);
        box.setPadding(new Insets(10));
        box.setPrefWidth(380);
        return box;
    }

    // ---------- Theme switching (pure styling, no logic) ----------

    public void applyLightTheme() {
        root.setStyle("-fx-background-color: #FAFAFA;");
        resultLabel.setStyle("-fx-text-fill: #212121;");
    }

    public void applyDarkTheme() {
        root.setStyle("-fx-background-color: #1E1E1E;");
        resultLabel.setStyle("-fx-text-fill: #FFFFFF;");
    }

    // ---------- Getters exposing nodes to the Controller ----------

    public BorderPane getRoot() {
        return root;
    }

    public TextField getExpressionField() {
        return expressionField;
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

    public Map<String, Button> getKeypadButtons() {
        return keypadButtons;
    }
}
