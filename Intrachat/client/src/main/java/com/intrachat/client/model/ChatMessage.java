package com.intrachat.client.model;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class ChatMessage {
    private String id;
    private String senderId;
    private String senderName;
    private String roomId;
    private String content;
    private String type;
    private long timestamp;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public String getRoomId() { return roomId; }
    public void setRoomId(String roomId) { this.roomId = roomId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public String getDisplayTime() {
        return DateTimeFormatter.ofPattern("HH:mm dd/MM").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(timestamp));
    }

    @Override
    public String toString() {
        return "[" + getDisplayTime() + "] " + senderName + ": " + content;
    }
}
