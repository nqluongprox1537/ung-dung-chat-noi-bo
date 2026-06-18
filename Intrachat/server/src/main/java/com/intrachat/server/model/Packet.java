package com.intrachat.server.model;

import com.google.gson.JsonObject;

public class Packet {
    public static final String LOGIN        = "LOGIN";
    public static final String REGISTER     = "REGISTER";
    public static final String SEND_MSG     = "SEND_MSG";
    public static final String GET_ROOMS    = "GET_ROOMS";
    public static final String GET_USERS    = "GET_USERS";
    public static final String GET_HISTORY  = "GET_HISTORY";
    public static final String CREATE_ROOM  = "CREATE_ROOM";
    public static final String DELETE_ROOM  = "DELETE_ROOM";
    public static final String TYPING       = "TYPING";
    public static final String STATUS       = "STATUS";
    public static final String LOCK_USER    = "LOCK_USER";
    public static final String UNLOCK_USER  = "UNLOCK_USER";
    public static final String DELETE_USER  = "DELETE_USER";
    public static final String UPDATE_ROLE  = "UPDATE_ROLE";
    public static final String SEARCH       = "SEARCH";
    public static final String EXPORT_HISTORY = "EXPORT_HISTORY";
    public static final String IMPORT_HISTORY = "IMPORT_HISTORY";

    public static final String AUTH_OK      = "AUTH_OK";
    public static final String AUTH_FAIL    = "AUTH_FAIL";
    public static final String MSG_IN       = "MSG_IN";
    public static final String ROOMS        = "ROOMS";
    public static final String USERS        = "USERS";
    public static final String HISTORY      = "HISTORY";
    public static final String USER_ONLINE  = "USER_ONLINE";
    public static final String USER_OFFLINE = "USER_OFFLINE";
    public static final String STATUS_UPD   = "STATUS_UPD";
    public static final String TYPING_IND   = "TYPING_IND";
    public static final String ROOM_CREATED = "ROOM_CREATED";
    public static final String ROOM_DELETED = "ROOM_DELETED";
    public static final String SEARCH_RESULT= "SEARCH_RESULT";
    public static final String USER_UPDATED = "USER_UPDATED";
    public static final String ERROR        = "ERROR";
    public static final String OK           = "OK";

    private String type;
    private JsonObject data;

    public Packet() {}

    public Packet(String type, JsonObject data) {
        this.type = type;
        this.data = data;
    }

    public String getType() { return type; }
    public JsonObject getData() { return data; }
    public void setType(String type) { this.type = type; }
    public void setData(JsonObject data) { this.data = data; }
}
