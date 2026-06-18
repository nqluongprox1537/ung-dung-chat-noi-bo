package com.intrachat.client.net;

import com.google.gson.JsonObject;

public interface ServerPacketListener {
    void onPacket(String type, JsonObject data);
    void onDisconnected(Exception e);
}
