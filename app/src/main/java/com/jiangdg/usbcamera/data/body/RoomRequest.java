package com.jiangdg.usbcamera.data.body;

public class RoomRequest {
    private String name;
    private String address;
    private String appId;
    private String appCertificate;

    public RoomRequest(String name, String address, String appId, String appCertificate) {
        this.name = name;
        this.address = address;
        this.appId = appId;
        this.appCertificate = appCertificate;
    }
}
