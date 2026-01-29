package com.jiangdg.usbcamera.view

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatButton
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.DialogFragment
import com.mkapp.zcam.R

public class SettingDialogFragment : DialogFragment() {
    var callback: SettingDialogInterface? = null
    public  var isMicOn: Boolean = false
    public  var isVibrateOn :Boolean = false
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return activity?.let {
            val builder = AlertDialog.Builder(it)
            // Get the layout inflater.
            val inflater = requireActivity().layoutInflater
            val settingView = inflater.inflate(R.layout.setting_fragment, null)

            val btnMicSetting = settingView.findViewById<SwitchCompat>(R.id.btnMic)
            val btnVibrateSetting = settingView.findViewById<SwitchCompat>(R.id.btnEnableVibrate)
            val buttonLogout = settingView.findViewById<AppCompatButton>(R.id.btnLogoutSettings)
            btnMicSetting.isChecked = isMicOn
            btnVibrateSetting.isChecked = isVibrateOn
            buttonLogout.setOnClickListener {
                callback?.onSettingLogout()
            }
            btnMicSetting.setOnCheckedChangeListener { compoundButton, b ->
                callback?.onSettingMic(b)
            }
            btnVibrateSetting.setOnCheckedChangeListener { compoundButton, b ->
                callback?.onSettingVibrate(b)
            }

            // Inflate and set the layout for the dialog.
            // Pass null as the parent view because it's going in the dialog
            // layout.
            builder.setView(settingView)
                .setNegativeButton(
                    "Đóng",
                    DialogInterface.OnClickListener { dialog, id ->
                        getDialog()?.cancel()
                    }
                )
            builder.create()
        } ?: throw IllegalStateException("Activity cannot be null")
    }

    companion object {
        var TAG = "SettingDialogFragment"
    }
}
