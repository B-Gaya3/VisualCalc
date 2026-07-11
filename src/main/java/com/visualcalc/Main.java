package com.visualcalc;

import com.visualcalc.controller.CalculatorController;
import com.visualcalc.view.CalculatorView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * Main is the entry point of the application and JavaFX's official
 * launch point (it extends Application). Its job is deliberately tiny:
 *
 *   1. Create the View
 *   2. Create the Controller and hand it the View
 *   3. Wrap the View's root node in a Scene
 *   4. Show the Stage
 *
 * It does NOT build UI, does NOT handle events, and does NOT contain
 * math logic. If this file starts growing, that's a signal that logic
 * is leaking into the wrong layer.
 */
public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        CalculatorView view = new CalculatorView();

        // The Controller wires itself to the View's buttons/fields in its
        // constructor. It also needs the Stage so it can resize the window
        // when the graph panel is shown or hidden.
        new CalculatorController(view, primaryStage);

        // The app opens calculator-only (no graph/history panel attached
        // yet), so the initial window is compact rather than the full
        // two-pane width.
        Scene scene = new Scene(view.getRoot(), 400, 600);

        primaryStage.setTitle("VisualCalc — Scientific Calculator & Graph Visualizer");
        var logoStream = getClass().getResourceAsStream("/images/logo.png");
        if (logoStream != null) {
            primaryStage.getIcons().add(new Image(logoStream));
        }
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(380);
        primaryStage.setMinHeight(560);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
