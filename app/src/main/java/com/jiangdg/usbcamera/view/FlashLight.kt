package com.jiangdg.usbcamera.view

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.camera2.* // ktlint-disable no-wildcard-imports
import android.os.Build
import android.util.Log
import android.view.Surface
import java.lang.Exception

class FlashLight(val context: Context) {
    private var cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager?
    private var mCameraDevice: CameraDevice? = null
    private var mSession: CameraCaptureSession? = null
    private var mBuilder: CaptureRequest.Builder? = null
    private val camId = cameraManager!!.cameraIdList.get(0)
    private val stateCallback = object : CameraDevice.StateCallback() {

        @SuppressLint("Recycle")
        override fun onOpened(camera: CameraDevice) {
            // get builder
            mCameraDevice = camera
            try {
                mBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_MANUAL)
                // flash on, default is on
                mBuilder!!.set(CaptureRequest.CONTROL_AE_MODE, CameraMetadata.CONTROL_AF_MODE_AUTO)
                mBuilder!!.set(CaptureRequest.FLASH_MODE, CameraMetadata.FLASH_MODE_TORCH)
                val list: MutableList<Surface> = ArrayList<Surface>()
                val mSurfaceTexture = SurfaceTexture(1)
                val mSurface = Surface(mSurfaceTexture)
                list.add(mSurface)
                mBuilder!!.addTarget(mSurface)
                camera.createCaptureSession(list, captureSessionCallback, null)
            } catch (e: CameraAccessException) {
                e.printStackTrace()
            }
        }

        override fun onDisconnected(camera: CameraDevice) {}
        override fun onError(camera: CameraDevice, error: Int) {}
    }

    private val captureSessionCallback = object : CameraCaptureSession.StateCallback() {
        override fun onConfigured(session: CameraCaptureSession) {
            mSession = session
            try {
                mSession?.setRepeatingRequest(mBuilder!!.build(), null, null)
            } catch (e: CameraAccessException) {
                e.printStackTrace()
            }
        }

        override fun onConfigureFailed(p0: CameraCaptureSession) {
        }
    }

    @SuppressLint("MissingPermission")
    fun turnOn(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                cameraManager?.setTorchMode(camId, true)
            } else {
                // Self Check Permission is not required in API < 23
                cameraManager?.openCamera(camId, stateCallback, null)
            }
            true
        } catch (e: Exception) {
            Log.e("Flashlight Turn On", "Camera does not have a flash unit.")
            false
        }
    }

    fun turnOff() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                cameraManager?.setTorchMode("0", false)
            } else {
                mCameraDevice?.close()
                mSession?.close()
                mCameraDevice = null
                mSession = null
            }
        } catch (e: Exception) {
            Log.e("Flashlight Turn Off", "Camera does not have a flash unit.")
        }
    }

    fun hasFlashLightFeature() = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
}