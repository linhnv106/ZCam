package com.jiangdg.usbcamera.data.entity;

public class RoomEntity {
    public String channelID;
    public String name;
    public String token;
    public String appID;

    public String getChannelID() {
        return channelID;
    }

    public void setChannelID(String channelID) {
        this.channelID = channelID;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getAppID() {
        return appID;
    }

    public void setAppID(String appID) {
        this.appID = appID;
    }

    public RoomEntity(String channelID, String name, String token, String appID) {
        this.channelID = channelID;
        this.name = name;
        this.token = token;
        this.appID = appID;
    }
}
