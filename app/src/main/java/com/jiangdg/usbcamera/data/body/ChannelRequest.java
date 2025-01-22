package com.jiangdg.usbcamera.data.body;

public class ChannelRequest {
    private String appId;
    private String appCertificate;

    public ChannelRequest(String appId, String appCertificate) {
        this.appId = appId;
        this.appCertificate = appCertificate;
    }
}
