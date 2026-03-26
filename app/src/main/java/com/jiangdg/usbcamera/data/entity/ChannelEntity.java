package com.jiangdg.usbcamera.data.entity;

public class ChannelEntity {
    public String channelID;
    public String name;
    public String token;
    public String appId;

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

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public ChannelEntity(String channelID, String name, String token, String appId) {
        this.channelID = channelID;
        this.name = name;
        this.token = token;
        this.appId = appId;
    }
}
