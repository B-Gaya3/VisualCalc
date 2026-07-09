package VisualCalc;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {

        Label titleLabel = new Label("VisualCalc");
        Label subtitleLabel = new Label("Calculator + Polynomial Graph Visualizer");

        TextField inputField = new TextField();
        inputField.setPromptText("Enter expression, example: 2 + 3");

        Button calculateButton = new Button("Calculate");
        Button clearButton = new Button("Clear");

        Label resultLabel = new Label("Result will appear here");

        HBox buttonBox = new HBox(10);
        buttonBox.getChildren().addAll(calculateButton, clearButton);

        VBox root = new VBox(15);
        root.getChildren().addAll(
                titleLabel,
                subtitleLabel,
                inputField,
                buttonBox,
                resultLabel
        );

        root.setStyle("-fx-padding: 30; -fx-alignment: center;");

        Scene scene = new Scene(root, 600, 400);

        primaryStage.setTitle("VisualCalc");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}