package com.jiangdg.usbcamera.view;


import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

public class CameraConfirmationDialogFragment extends DialogFragment {
    public CameraConfirmationDialogFragmentCallBack  callback;
    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        return new AlertDialog.Builder(requireContext())
                .setMessage("Vui lòng chọn định dạng camera video")
                .setPositiveButton("MJPEG", (dialog, which) -> {
                    callback.onSelectedFormat(1);
                } )
                .setNegativeButton("YUYV", (dialog, which) -> {
                    callback.onSelectedFormat(0);
                } )
                .setCancelable(false)
                .create();
    }

    public static String TAG = "PurchaseConfirmationDialog";
}
