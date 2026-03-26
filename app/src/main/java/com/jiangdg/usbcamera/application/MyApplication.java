package com.jiangdg.usbcamera.application;

import android.app.Application;

import com.google.firebase.FirebaseApp;
import com.jiangdg.usbcamera.UVCCameraHelper;
import com.jiangdg.usbcamera.data.entity.ChannelEntity;
import com.jiangdg.usbcamera.data.entity.RoomEntity;
import com.jiangdg.usbcamera.utils.CrashHandler;

/**application class
 *
 * Created by jianddongguo on 2017/7/20.
 */

public class MyApplication extends Application {
    private CrashHandler mCrashHandler;
    // File Directory in sd card
    public static final String DIRECTORY_NAME = "USBCamera";
    private GlobalSettings globalSettings;


    public RoomEntity channel = new RoomEntity("","","","");
    @Override
    public void onCreate() {
        super.onCreate();
        mCrashHandler = CrashHandler.getInstance();
        mCrashHandler.init(getApplicationContext(), getClass());
        FirebaseApp.initializeApp(this);
    }

    public GlobalSettings getGlobalSettings() {
        if(globalSettings == null){
            globalSettings = new GlobalSettings();
        }
        return globalSettings;
    }


}
