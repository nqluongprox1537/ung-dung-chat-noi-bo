package com.intrachat.client.ui;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.intrachat.client.model.ChatMessage;
import com.intrachat.client.model.ClientUser;
import com.intrachat.client.model.RoomItem;
import com.intrachat.client.net.ClientConnection;
import com.intrachat.client.net.PacketType;
import com.intrachat.client.net.ServerPacketListener;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class MainView {
    private final ClientConnection connection;
    private final ClientUser currentUser;
    private final Gson gson = new Gson();
    private final ObservableList<RoomItem> rooms = FXCollections.observableArrayList();
    private final ObservableList<ClientUser> users = FXCollections.observableArrayList();
    private final ObservableList<ChatMessage> messages = FXCollections.observableArrayList();
    private ListView<RoomItem> roomList;
    private ListView<ClientUser> userList;
    private ListView<ChatMessage> messageList;
    private TextField inputField;
    private TextField searchField;
    private Label roomTitle;
    private RoomItem selectedRoom;

    public MainView(ClientConnection connection, ClientUser currentUser) {
        this.connection = connection;
        this.currentUser = currentUser;
    }

    public Parent create() {
        connection.setListener(new ServerPacketListener() {
            @Override
            public void onPacket(String type, JsonObject data) {
                Platform.runLater(() -> handlePacket(type, data));
            }

            @Override
            public void onDisconnected(Exception e) {
                Platform.runLater(() -> AlertUtil.error("Đã mất kết nối tới server"));
            }
        });

        BorderPane root = new BorderPane();
        root.setTop(createTopBar());
        root.setLeft(createRoomPanel());
        root.setCenter(createChatPanel());
        root.setRight(createUserPanel());
        root.getStyleClass().add("main-root");

        connection.send(PacketType.GET_ROOMS, new JsonObject());
        connection.send(PacketType.GET_USERS, new JsonObject());
        return root;
    }

    private Parent createTopBar() {
        MenuBar menuBar = new MenuBar();
        Menu fileMenu = new Menu("File");
        MenuItem exportItem = new MenuItem("Export lịch sử phòng đang chọn");
        MenuItem importItem = new MenuItem("Import lịch sử CSV vào phòng đang chọn");
        MenuItem exitItem = new MenuItem("Thoát");
        exportItem.setOnAction(e -> exportHistory());
        importItem.setOnAction(e -> importHistory());
        exitItem.setOnAction(e -> Platform.exit());
        fileMenu.getItems().addAll(exportItem, importItem, new SeparatorMenuItem(), exitItem);

        Menu adminMenu = new Menu("Admin");
        MenuItem roomItem = new MenuItem("Quản lý phòng chat");
        MenuItem userItem = new MenuItem("Quản lý tài khoản");
        roomItem.setOnAction(e -> showRoomDialog());
        userItem.setOnAction(e -> showUserDialog());
        adminMenu.getItems().addAll(roomItem, userItem);
        adminMenu.setDisable(!"ADMIN".equals(currentUser.getRole()));

        Menu statusMenu = new Menu("Trạng thái");
        for (String s : new String[]{"ONLINE", "AWAY", "BUSY"}) {
            MenuItem item = new MenuItem(s);
            item.setOnAction(e -> updateStatus(s));
            statusMenu.getItems().add(item);
        }

        Label userLabel = new Label("Xin chào, " + currentUser.getFullName() + " (" + currentUser.getRole() + ")");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        menuBar.getMenus().addAll(fileMenu, adminMenu, statusMenu);
        HBox box = new HBox(10, menuBar, spacer, userLabel);
        box.setPadding(new Insets(5, 10, 5, 5));
        box.getStyleClass().add("top-bar");
        return box;
    }

    private Parent createRoomPanel() {
        roomList = new ListView<>(rooms);
        roomList.setPrefWidth(210);
        roomList.getSelectionModel().selectedItemProperty().addListener((obs, oldRoom, newRoom) -> {
            if (newRoom != null) selectRoom(newRoom);
        });
        VBox box = new VBox(8, new Label("Phòng chat"), roomList);
        box.setPadding(new Insets(10));
        return box;
    }

    private Parent createUserPanel() {
        userList = new ListView<>(users);
        userList.setPrefWidth(230);
        VBox box = new VBox(8, new Label("Người dùng"), userList);
        box.setPadding(new Insets(10));
        return box;
    }

    private Parent createChatPanel() {
        roomTitle = new Label("Chọn phòng để bắt đầu chat");
        roomTitle.getStyleClass().add("room-title");
        searchField = new TextField();
        searchField.setPromptText("Tìm trong phòng...");
        Button searchButton = new Button("Tìm");
        searchButton.setOnAction(e -> searchMessages());
        HBox searchBox = new HBox(8, searchField, searchButton);
        HBox.setHgrow(searchField, Priority.ALWAYS);

        messageList = new ListView<>(messages);
        messageList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(ChatMessage item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
                setWrapText(true);
            }
        });

        inputField = new TextField();
        inputField.setPromptText("Nhập tin nhắn...");
        inputField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) sendMessage();
        });
        Button sendButton = new Button("Gửi");
        sendButton.setOnAction(e -> sendMessage());
        HBox inputBox = new HBox(8, inputField, sendButton);
        HBox.setHgrow(inputField, Priority.ALWAYS);

        VBox box = new VBox(10, roomTitle, searchBox, messageList, inputBox);
        box.setPadding(new Insets(10));
        VBox.setVgrow(messageList, Priority.ALWAYS);
        return box;
    }

    private void handlePacket(String type, JsonObject data) {
        switch (type) {
            case PacketType.ROOMS -> setRooms(data.getAsJsonArray("rooms"));
            case PacketType.USERS -> setUsers(data.getAsJsonArray("users"));
            case PacketType.HISTORY -> setHistory(data);
            case PacketType.MSG_IN -> addMessage(data.getAsJsonObject("message"));
            case PacketType.SEARCH_RESULT -> showSearchResults(data);
            case PacketType.ERROR -> AlertUtil.error(data.has("message") ? data.get("message").getAsString() : "Có lỗi xảy ra");
            case PacketType.OK -> handleOk(data);
            case PacketType.ROOM_CREATED, PacketType.ROOM_DELETED, PacketType.USER_UPDATED, PacketType.USER_ONLINE, PacketType.USER_OFFLINE, PacketType.STATUS_UPD -> {
                connection.send(PacketType.GET_ROOMS, new JsonObject());
                connection.send(PacketType.GET_USERS, new JsonObject());
            }
            default -> {}
        }
    }

    private void setRooms(JsonArray array) {
        rooms.clear();
        if (array != null) {
            array.forEach(e -> rooms.add(gson.fromJson(e, RoomItem.class)));
        }
        if (selectedRoom == null && !rooms.isEmpty()) {
            roomList.getSelectionModel().select(0);
        }
    }

    private void setUsers(JsonArray array) {
        users.clear();
        if (array != null) {
            array.forEach(e -> users.add(gson.fromJson(e, ClientUser.class)));
        }
    }

    private void setHistory(JsonObject data) {
        String roomId = data.has("roomId") ? data.get("roomId").getAsString() : "";
        if (selectedRoom == null || !selectedRoom.getId().equals(roomId)) return;
        messages.clear();
        JsonArray array = data.getAsJsonArray("messages");
        if (array != null) {
            array.forEach(e -> messages.add(gson.fromJson(e, ChatMessage.class)));
        }
        scrollToBottom();
    }

    private void addMessage(JsonObject obj) {
        ChatMessage msg = gson.fromJson(obj, ChatMessage.class);
        if (selectedRoom != null && selectedRoom.getId().equals(msg.getRoomId())) {
            messages.add(msg);
            scrollToBottom();
        }
    }

    private void selectRoom(RoomItem room) {
        selectedRoom = room;
        roomTitle.setText("# " + room.getName() + " - " + (room.getDescription() == null ? "" : room.getDescription()));
        JsonObject data = new JsonObject();
        data.addProperty("roomId", room.getId());
        connection.send(PacketType.GET_HISTORY, data);
    }

    private void sendMessage() {
        if (selectedRoom == null) {
            AlertUtil.error("Bạn chưa chọn phòng chat");
            return;
        }
        String content = inputField.getText().trim();
        if (content.isEmpty()) return;
        JsonObject data = new JsonObject();
        data.addProperty("roomId", selectedRoom.getId());
        data.addProperty("content", content);
        connection.send(PacketType.SEND_MSG, data);
        inputField.clear();
    }

    private void searchMessages() {
        if (selectedRoom == null) return;
        JsonObject data = new JsonObject();
        data.addProperty("roomId", selectedRoom.getId());
        data.addProperty("keyword", searchField.getText().trim());
        connection.send(PacketType.SEARCH, data);
    }

    private void showSearchResults(JsonObject data) {
        JsonArray array = data.getAsJsonArray("messages");
        ObservableList<ChatMessage> result = FXCollections.observableArrayList();
        if (array != null) array.forEach(e -> result.add(gson.fromJson(e, ChatMessage.class)));
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Kết quả tìm kiếm");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        ListView<ChatMessage> list = new ListView<>(result);
        list.setPrefSize(650, 400);
        dialog.getDialogPane().setContent(list);
        dialog.showAndWait();
    }

    private void showRoomDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Quản lý phòng chat");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        TableView<RoomItem> table = new TableView<>(rooms);
        TableColumn<RoomItem, String> nameCol = new TableColumn<>("Tên phòng");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        TableColumn<RoomItem, String> descCol = new TableColumn<>("Mô tả");
        descCol.setCellValueFactory(new PropertyValueFactory<>("description"));
        table.getColumns().addAll(nameCol, descCol);
        table.setPrefSize(550, 300);

        TextField name = new TextField();
        name.setPromptText("Tên phòng mới");
        TextField desc = new TextField();
        desc.setPromptText("Mô tả");
        Button add = new Button("Thêm phòng");
        Button delete = new Button("Xoá phòng");
        add.setOnAction(e -> {
            JsonObject data = new JsonObject();
            data.addProperty("name", name.getText().trim());
            data.addProperty("description", desc.getText().trim());
            connection.send(PacketType.CREATE_ROOM, data);
            name.clear(); desc.clear();
        });
        delete.setOnAction(e -> {
            RoomItem selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                JsonObject data = new JsonObject();
                data.addProperty("roomId", selected.getId());
                connection.send(PacketType.DELETE_ROOM, data);
            }
        });
        VBox content = new VBox(10, table, new HBox(8, name, desc, add, delete));
        content.setPadding(new Insets(10));
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    private void showUserDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Quản lý tài khoản");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        TableView<ClientUser> table = new TableView<>(users);
        TableColumn<ClientUser, String> usernameCol = new TableColumn<>("Username");
        usernameCol.setCellValueFactory(new PropertyValueFactory<>("username"));
        TableColumn<ClientUser, String> nameCol = new TableColumn<>("Họ tên");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        TableColumn<ClientUser, String> roleCol = new TableColumn<>("Role");
        roleCol.setCellValueFactory(new PropertyValueFactory<>("role"));
        TableColumn<ClientUser, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        TableColumn<ClientUser, String> lockedCol = new TableColumn<>("Locked");
        lockedCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isLocked() ? "YES" : "NO"));
        table.getColumns().addAll(usernameCol, nameCol, roleCol, statusCol, lockedCol);
        table.setPrefSize(700, 350);

        Button lock = new Button("Khoá");
        Button unlock = new Button("Mở khoá");
        Button delete = new Button("Xoá");
        Button setAdmin = new Button("Set ADMIN");
        Button setUser = new Button("Set USER");
        lock.setOnAction(e -> userAction(table.getSelectionModel().getSelectedItem(), PacketType.LOCK_USER, null));
        unlock.setOnAction(e -> userAction(table.getSelectionModel().getSelectedItem(), PacketType.UNLOCK_USER, null));
        delete.setOnAction(e -> userAction(table.getSelectionModel().getSelectedItem(), PacketType.DELETE_USER, null));
        setAdmin.setOnAction(e -> userAction(table.getSelectionModel().getSelectedItem(), PacketType.UPDATE_ROLE, "ADMIN"));
        setUser.setOnAction(e -> userAction(table.getSelectionModel().getSelectedItem(), PacketType.UPDATE_ROLE, "USER"));
        VBox content = new VBox(10, table, new HBox(8, lock, unlock, delete, setAdmin, setUser));
        content.setPadding(new Insets(10));
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    private void userAction(ClientUser user, String action, String role) {
        if (user == null) return;
        JsonObject data = new JsonObject();
        data.addProperty("userId", user.getId());
        if (role != null) data.addProperty("role", role);
        connection.send(action, data);
    }

    private void updateStatus(String status) {
        JsonObject data = new JsonObject();
        data.addProperty("status", status);
        connection.send(PacketType.STATUS, data);
    }

    private void exportHistory() {
        if (selectedRoom == null) return;
        JsonObject data = new JsonObject();
        data.addProperty("roomId", selectedRoom.getId());
        connection.send(PacketType.EXPORT_HISTORY, data);
    }

    private void importHistory() {
        if (selectedRoom == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn file CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File file = chooser.showOpenDialog(null);
        if (file == null) return;
        try {
            JsonObject data = new JsonObject();
            data.addProperty("roomId", selectedRoom.getId());
            data.addProperty("csv", Files.readString(file.toPath(), StandardCharsets.UTF_8));
            connection.send(PacketType.IMPORT_HISTORY, data);
        } catch (Exception e) {
            AlertUtil.error("Không đọc được file: " + e.getMessage());
        }
    }

    private void handleOk(JsonObject data) {
        if (data.has("csv")) {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Lưu lịch sử chat");
            chooser.setInitialFileName("chat-history.csv");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
            File file = chooser.showSaveDialog(null);
            if (file != null) {
                try {
                    Files.writeString(file.toPath(), data.get("csv").getAsString(), StandardCharsets.UTF_8);
                    AlertUtil.info("Export thành công: " + file.getAbsolutePath());
                } catch (Exception e) {
                    AlertUtil.error("Không ghi được file: " + e.getMessage());
                }
            }
        } else if (data.has("message")) {
            AlertUtil.info(data.get("message").getAsString());
        }
    }

    private void scrollToBottom() {
        if (!messages.isEmpty()) {
            messageList.scrollTo(messages.size() - 1);
        }
    }
}
