package com.intrachat.client.ui;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.intrachat.client.MainApp;
import com.intrachat.client.model.ClientUser;
import com.intrachat.client.net.ClientConnection;
import com.intrachat.client.net.PacketType;
import com.intrachat.client.net.ServerPacketListener;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public class LoginView {
    private final MainApp app;
    private final ClientConnection connection = new ClientConnection();
    private final Gson gson = new Gson();
    private TextField hostField;
    private TextField portField;
    private TextField usernameField;
    private PasswordField passwordField;
    private Label statusLabel;

    public LoginView(MainApp app) {
        this.app = app;
    }

    public Parent create() {
        Label title = new Label("IntraChat");
        title.getStyleClass().add("title");

        hostField = new TextField("localhost");
        portField = new TextField("9000");
        usernameField = new TextField("admin");
        passwordField = new PasswordField();
        passwordField.setText("admin123");
        statusLabel = new Label("");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("Server"), hostField);
        form.addRow(1, new Label("Port"), portField);
        form.addRow(2, new Label("Username"), usernameField);
        form.addRow(3, new Label("Password"), passwordField);

        Button loginButton = new Button("Đăng nhập");
        Button registerButton = new Button("Đăng ký");
        loginButton.setDefaultButton(true);
        loginButton.setMaxWidth(Double.MAX_VALUE);
        registerButton.setMaxWidth(Double.MAX_VALUE);

        loginButton.setOnAction(e -> login());
        registerButton.setOnAction(e -> showRegisterDialog());

        VBox root = new VBox(15, title, form, loginButton, registerButton, statusLabel);
        root.setPadding(new Insets(35));
        root.setAlignment(Pos.CENTER);
        root.getStyleClass().add("login-root");
        return root;
    }

    private void login() {
        tryConnect();
        JsonObject data = new JsonObject();
        data.addProperty("username", usernameField.getText().trim());
        data.addProperty("password", passwordField.getText());
        connection.send(PacketType.LOGIN, data);
        statusLabel.setText("Đang đăng nhập...");
    }

    private void tryConnect() {
        if (connection.isConnected()) return;
        try {
            connection.setListener(new ServerPacketListener() {
                @Override
                public void onPacket(String type, JsonObject data) {
                    Platform.runLater(() -> handlePacket(type, data));
                }

                @Override
                public void onDisconnected(Exception e) {
                    Platform.runLater(() -> statusLabel.setText("Mất kết nối server"));
                }
            });
            connection.connect(hostField.getText().trim(), Integer.parseInt(portField.getText().trim()));
        } catch (Exception e) {
            AlertUtil.error("Không kết nối được server: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void handlePacket(String type, JsonObject data) {
        switch (type) {
            case PacketType.AUTH_OK -> {
                ClientUser user = gson.fromJson(data.getAsJsonObject("user"), ClientUser.class);
                app.showMain(connection, user);
            }
            case PacketType.AUTH_FAIL -> statusLabel.setText(data.get("message").getAsString());
            case PacketType.OK -> AlertUtil.info(data.has("message") ? data.get("message").getAsString() : "Thành công");
            case PacketType.ERROR -> AlertUtil.error(data.has("message") ? data.get("message").getAsString() : "Có lỗi xảy ra");
            default -> {}
        }
    }

    private void showRegisterDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Đăng ký tài khoản");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField username = new TextField();
        PasswordField password = new PasswordField();
        TextField fullName = new TextField();
        TextField email = new TextField();
        TextField department = new TextField();

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));
        grid.addRow(0, new Label("Username"), username);
        grid.addRow(1, new Label("Password"), password);
        grid.addRow(2, new Label("Họ tên"), fullName);
        grid.addRow(3, new Label("Email"), email);
        grid.addRow(4, new Label("Phòng ban"), department);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(button -> {
            if (button == ButtonType.OK) {
                tryConnect();
                JsonObject data = new JsonObject();
                data.addProperty("username", username.getText().trim());
                data.addProperty("password", password.getText());
                data.addProperty("fullName", fullName.getText().trim());
                data.addProperty("email", email.getText().trim());
                data.addProperty("department", department.getText().trim());
                connection.send(PacketType.REGISTER, data);
            }
            return null;
        });
        dialog.showAndWait();
    }
}
