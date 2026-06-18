# IntraChat - Ứng dụng chat nội bộ JavaFX Client/Server

## 1. Chức năng đã làm

- Đăng nhập / đăng ký tài khoản.
- Phân quyền ADMIN / USER.
- Server Socket TCP/IP, mỗi client xử lý bằng ThreadPool.
- Client JavaFX không kết nối trực tiếp database.
- SQLite database với 5 bảng: `users`, `rooms`, `room_members`, `messages`, `system_logs`.
- DAO rõ ràng: `UserDAO`, `RoomDAO`, `MessageDAO`.
- Chat nhóm nhiều client, lưu lịch sử tin nhắn.
- Thông báo user online/offline/status.
- Admin quản lý tài khoản: khoá, mở khoá, xoá, đổi role.
- Admin quản lý phòng: thêm/xoá phòng chat.
- Tìm kiếm tin nhắn trong phòng.
- Export/import lịch sử chat CSV.
- Hash password bằng BCrypt.
- Mã hoá nội dung tin nhắn trong database bằng AES.
- Ghi log ra file `server.log` và bảng `system_logs`.

## 2. Tài khoản mẫu

Sau khi chạy server lần đầu, hệ thống tự tạo database `intrachat.db`.

| Role | Username | Password |
|---|---|---|
| ADMIN | admin | admin123 |
| USER | user | user123 |

## 3. Cách chạy bằng IntelliJ IDEA

1. Mở thư mục `intrachat` bằng IntelliJ.
2. Chờ Maven tải dependencies.
3. Chạy server:
   - Mở file `server/src/main/java/com/intrachat/server/Main.java`
   - Run `Main`
4. Chạy client:
   - Mở Maven panel → `intrachat-client` → Plugins → `javafx` → `javafx:run`
   - Hoặc dùng terminal: `cd client && mvn javafx:run`
5. Muốn test nhiều client: mở nhiều cửa sổ client cùng lúc.

## 4. Cách chạy bằng terminal

### Windows

```bat
run-server.bat
run-client.bat
```

### macOS/Linux

```bash
chmod +x run-server.sh run-client.sh
./run-server.sh
./run-client.sh
```

## 5. Cấu trúc project

```text
intrachat/
├── pom.xml
├── server/
│   ├── pom.xml
│   └── src/main/java/com/intrachat/server/
│       ├── dao/
│       ├── model/
│       ├── net/
│       ├── service/
│       └── util/
└── client/
    ├── pom.xml
    └── src/main/java/com/intrachat/client/
        ├── model/
        ├── net/
        └── ui/
```

## 6. Database

Database dùng SQLite nên không cần cài MySQL/XAMPP. File database được tạo tự động tại:

```text
server/intrachat.db
```

Schema nằm ở:

```text
server/src/main/resources/schema.sql
```

## 7. Ghi chú khi báo cáo

Bạn có thể trình bày kiến trúc như sau:

```text
JavaFX Client → ClientConnection → Socket JSON → ServerSocket → ClientHandler Thread → Service → DAO → SQLite
```

Password được hash bằng BCrypt, còn nội dung tin nhắn được mã hoá AES trước khi lưu vào bảng `messages`.
