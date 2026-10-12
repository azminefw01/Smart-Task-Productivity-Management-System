package com.stpms.ui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class JavaFxLauncher extends Application {

    private com.stpms.Application backendApp;

    @Override
    public void start(Stage primaryStage) {
        try {
            backendApp = new com.stpms.Application();

            TaskManagementView taskManagementView =
                    new TaskManagementView(backendApp);

            Scene scene = new Scene(
                    taskManagementView.getView(),
                    1200,
                    750
            );

            ThemeManager.applyTheme(
                    scene,
                    ThemeManager.Theme.DARK
            );

            primaryStage.setTitle(
                    "STPMS - Smart Task & Productivity Management System"
            );

            primaryStage.setMinWidth(950);
            primaryStage.setMinHeight(650);
            primaryStage.setScene(scene);
            primaryStage.show();

        } catch (Exception e) {
            e.printStackTrace();
            showDatabaseErrorAndExit();
        }
    }

    private void showDatabaseErrorAndExit() {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Startup Error");
        alert.setHeaderText("Unable to start STPMS");
        alert.setContentText(
                "The application could not be initialized. " +
                        "Please check the database connection and application logs."
        );
        alert.showAndWait();

        System.exit(1);
    }

    @Override
    public void stop() {
        if (backendApp != null) {
            backendApp.shutdown();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}