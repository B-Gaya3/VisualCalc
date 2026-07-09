package com.visualcalc;

import com.visualcalc.controller.CalculatorController;
import com.visualcalc.view.CalculatorView;
import javafx.application.Application;
import javafx.scene.Scene;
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
        // constructor — we don't need to keep a reference to it here.
        new CalculatorController(view);

        Scene scene = new Scene(view.getRoot(), 760, 560);

        primaryStage.setTitle("VisualCalc — Scientific Calculator & Graph Visualizer");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(700);
        primaryStage.setMinHeight(520);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
