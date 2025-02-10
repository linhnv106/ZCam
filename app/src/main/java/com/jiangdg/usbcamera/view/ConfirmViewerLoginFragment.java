package com.jiangdg.usbcamera.view;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;


public class ConfirmViewerLoginFragment extends DialogFragment {
    public ConfirmViewerLoginFragmentCallBack  callback;
    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        return new AlertDialog.Builder(requireContext())
                .setMessage("Tài khoản đang đăng nhập ở thiết bị khác! Bạn có muốn đăng nhập trên thiết bị này?")
                .setPositiveButton("Đăng nhập", (dialog, which) -> {
                    callback.onConfirmViewerLogin(true);
                } )
                .setNegativeButton("Huỷ", (dialog, which) -> {
                    callback.onConfirmViewerLogin(false);
                } )
                .setCancelable(false)
                .create();
    }

    public static String TAG = "ConfirmViewerLoginFragment";
}