package com.jiangdg.usbcamera.data.local;

import android.content.Context;
import android.content.SharedPreferences;

public class UserPreference {
    private static final String USB_CAMERA = "usb_camera";

    public static void setUserName(Context context, String userName) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        SharedPreferences.Editor editor = sharedpreferences.edit();

        editor.putString("name", userName);
        editor.apply();
    }

    public static void setUserPassword(Context context, String userName,String password) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        SharedPreferences.Editor editor = sharedpreferences.edit();

        editor.putString(userName, password);
        editor.apply();
    }
    public static void setUserMode(Context context, String mode) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        SharedPreferences.Editor editor = sharedpreferences.edit();

        editor.putString("mode", mode);
        editor.apply();
    }
    public static String getUserName(Context context) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        return sharedpreferences.getString("name", "");
    }

    public static String getUserPassword(Context context,String userName) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        return sharedpreferences.getString(userName, "");
    }

    public static String getUserMode(Context context) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        return sharedpreferences.getString("mode", "");
    }
    public  static void clear(Context context) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);
        sharedpreferences.edit().clear().commit();
    }

    public static void setUserToken(Context context, String token) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        SharedPreferences.Editor editor = sharedpreferences.edit();

        editor.putString("token", token);
        editor.apply();
    }

    public static String getUserToken(Context context) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        return sharedpreferences.getString("token", "");
    }

    public static void setUserDeviceId(Context context, String deviceId) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        SharedPreferences.Editor editor = sharedpreferences.edit();

        editor.putString("deviceId", deviceId);
        editor.apply();
    }

    public static String getUserDeviceId(Context context) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        return sharedpreferences.getString("deviceId", "");
    }

    public static void setUserAppId(Context context, String appId) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        SharedPreferences.Editor editor = sharedpreferences.edit();

        editor.putString("appId", appId);
        editor.apply();
    }

    public static String getUserAppId(Context context) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        return sharedpreferences.getString("appId", "");
    }

    public static void setAppCertId(Context context, String appCertId) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        SharedPreferences.Editor editor = sharedpreferences.edit();

        editor.putString("appCertId", appCertId);
        editor.apply();
    }

    public static String getAppCertId(Context context) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        return sharedpreferences.getString("appCertId", "");
    }

    public static void setUserCameraMode(Context context, int mode) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        SharedPreferences.Editor editor = sharedpreferences.edit();

        editor.putInt("modeFormat", mode);
        editor.apply();
    }
    public static int getUserCameraMode(Context context) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        return sharedpreferences.getInt("modeFormat", 1);
    }

    public static Boolean getForceLogoutMode(Context context) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        return sharedpreferences.getBoolean("forceLogout", false);
    }

    public static void setForceLogoutMode(Context context,Boolean forceLogout) {
        SharedPreferences sharedpreferences = context.getSharedPreferences(USB_CAMERA, Context.MODE_PRIVATE);

        SharedPreferences.Editor editor = sharedpreferences.edit();

        editor.putBoolean("forceLogout", forceLogout);
        editor.apply();
    }
}
