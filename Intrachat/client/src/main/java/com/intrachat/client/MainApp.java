package com.intrachat.client;

import com.intrachat.client.model.ClientUser;
import com.intrachat.client.net.ClientConnection;
import com.intrachat.client.ui.LoginView;
import com.intrachat.client.ui.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {
    private Stage primaryStage;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        showLogin();
    }

    public void showLogin() {
        Scene scene = new Scene(new LoginView(this).create(), 430, 430);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        primaryStage.setTitle("IntraChat - Login");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public void showMain(ClientConnection connection, ClientUser user) {
        Scene scene = new Scene(new MainView(connection, user).create(), 1100, 700);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        primaryStage.setTitle("IntraChat - " + user.getUsername());
        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
