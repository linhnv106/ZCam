package com.jiangdg.usbcamera.view

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.SurfaceTexture
import android.hardware.camera2.* // ktlint-disable no-wildcard-imports
import android.os.Build
import android.util.Log
import android.view.Surface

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
//                enableFlash()
                mBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_MANUAL)
                // flash on, default is on
                mBuilder!!.set(CaptureRequest.CONTROL_AE_MODE, CameraMetadata.CONTROL_AE_MODE_ON)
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
        Log.e("Flashlight Turn On", ">>" + cameraManager!!.cameraIdList.get(0))

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                cameraManager?.setTorchMode(camId, true)
            } else {
                // Self Check Permission is not required in API < 23
                cameraManager?.openCamera(camId, stateCallback, null)
            }
            true
        } catch (e: CameraAccessException) {
            Log.e("Flashlight Turn On", "Camera does not have a flash unit." + e.printStackTrace())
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
        } catch (e: CameraAccessException) {
            Log.e("Flashlight Turn Off", "Camera does not have a flash unit.")
        }
    }

    // Source - https://stackoverflow.com/a/70531533
// Posted by Hasnat Ahmad
// Retrieved 2026-02-09, License - CC BY-SA 4.0

    private fun enableFlash() {
        // isTorchON = true
        mSession?.stopRepeating()

        // camera is a DeviceCamera object
        // fragmentCameraBinding.viewFinder is a AutoSurfaceView
        // session is a CameraCaptureSession
        val list: MutableList<Surface> = ArrayList<Surface>()
        val mSurfaceTexture = SurfaceTexture(1)
        val mSurface = Surface(mSurfaceTexture)
        list.add(mSurface)
        val captureRequest = mCameraDevice?.createCaptureRequest(
            CameraDevice.TEMPLATE_PREVIEW
        )?.apply { addTarget(mSurface) }

        captureRequest?.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH)
        captureRequest?.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)

        mSession?.setRepeatingRequest(captureRequest!!.build(), null, null)
    }

    private fun disableFlash() {
        // isTorchON = false

//        session.stopRepeating()
//
//        val captureRequest = camera.createCaptureRequest(
//            CameraDevice.TEMPLATE_PREVIEW).apply { addTarget(fragmentCameraBinding.viewFinder.holder.surface) }
//
//        session.setRepeatingRequest(captureRequest.build(), null, cameraHandler)
    }

    fun hasFlashLightFeature() = true
}
