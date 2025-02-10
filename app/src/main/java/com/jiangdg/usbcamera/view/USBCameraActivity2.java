package com.jiangdg.usbcamera.view;


import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.hardware.usb.UsbDevice;
import android.media.projection.MediaProjectionManager;
import android.opengl.EGLSurface;
import android.opengl.GLES11Ext;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.text.TextUtils;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.Surface;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.RelativeLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.jiangdg.usbcamera.UVCCameraHelper;
import com.jiangdg.usbcamera.application.MyApplication;
import com.jiangdg.usbcamera.data.body.RoomRequest;
import com.jiangdg.usbcamera.data.entity.RoomEntity;
import com.jiangdg.usbcamera.data.local.UserPreference;
import com.jiangdg.usbcamera.data.network.RetrofitClient;
import com.jiangdg.usbcamera.utils.AgoraVideoRender;
import com.jiangdg.usbcamera.utils.AgoraVideoSource;
import com.jiangdg.usbcamera.utils.Alert;
import com.jiangdg.usbcamera.utils.FileUtils;
import com.mkapp.zcam.R;
import com.serenegiant.usb.CameraDialog;
import com.serenegiant.usb.Size;
import com.serenegiant.usb.USBMonitor;
import com.serenegiant.usb.common.AbstractUVCCameraHandler;
import com.serenegiant.usb.widget.CameraViewInterface;
import com.serenegiant.usb.widget.UVCCameraTextureView;

import java.util.ArrayList;

import butterknife.BindView;
import butterknife.ButterKnife;
import io.agora.advancedvideo.externvideosource.ExternalVideoInputService;
import io.agora.advancedvideo.externvideosource.IExternalVideoInputService;
import io.agora.api.component.Constant;
import io.agora.api.component.gles.ProgramTextureOES;
import io.agora.api.component.gles.core.GlUtil;
import io.agora.rtc.Constants;
import io.agora.rtc.IRtcEngineEventHandler;
import io.agora.rtc.RtcEngine;
import io.agora.rtc.gdp.EglCore;
import io.agora.rtc.mediaio.AgoraDefaultSource;
import io.agora.rtc.mediaio.MediaIO;
import io.agora.rtc.models.ChannelMediaOptions;
import io.agora.rtc.video.CameraCapturerConfiguration;
import io.agora.rtc.video.VideoCanvas;
import io.agora.rtc.video.VideoEncoderConfiguration;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import static io.agora.api.component.Constant.ENGINE;


import static io.agora.rtc.video.VideoCanvas.RENDER_MODE_FIT;
import static io.agora.rtc.video.VideoEncoderConfiguration.DEFAULT_MIN_BITRATE;
import static io.agora.rtc.video.VideoEncoderConfiguration.STANDARD_BITRATE;

/**
 * UVCCamera use demo
 * <p>
 * Created by jiangdongguo on 2017/9/30.
 */

public class USBCameraActivity2 extends AppCompatActivity implements CameraDialog.CameraDialogParent, CameraViewInterface.Callback, TextureView.SurfaceTextureListener, SurfaceTexture.OnFrameAvailableListener {
    private static final String TAG = "DUCNT";

    private static final int CAMERA_FRONT = 1;
    private static final int CAMERA_BACK = 2;
    private static final int CAMERA_USB = 3;
    private static final int PROJECTION_REQ_CODE = 1 << 2;

    @BindView(R.id.camera_view)
    public UVCCameraTextureView mUsbCameraView;
    @BindView(R.id.toolbar)
    public Toolbar mToolbar;
    @BindView(R.id.seekbar_brightness)
    public SeekBar mSeekBrightness;

    @BindView(R.id.fl_local)
    public FrameLayout fl_local;

//    @BindView(R.id.mode)
//    public Spinner mMode;
    @BindView(R.id.content)
    public RelativeLayout mContent;
    @BindView(R.id.not_found)
    public View mNotFound;
    @BindView(R.id.root)
    public View mRoot;

    private UVCCameraHelper mCameraHelper;
    private CameraViewInterface mUVCCameraView;
    private AlertDialog mDialog;

    private boolean isRequest;
    private boolean isPreview;

    private int mPreviewTexture;
    private SurfaceTexture mPreviewSurfaceTexture;
    private EglCore mEglCore;
    private EGLSurface mDummySurface;
    private EGLSurface mDrawSurface;
    private int mFacing = Camera.CameraInfo.CAMERA_FACING_FRONT;
    private boolean mPreviewing = false;
    private int mSurfaceWidth;
    private int mSurfaceHeight;
    private boolean mTextureDestroyed;
    private ProgramTextureOES mProgram;
    private AgoraVideoSource mSource;
    private AgoraVideoRender mRender;
    protected Handler handler;
    private String mChannel = "";
    private String mToken = "";
    private Boolean mIsHost = true;
    private int mCameraType = CAMERA_USB;
    private SurfaceView surfaceView;
    private Size supportSize;
    private UsbDevice mDevice;
    private int remoteUid;
    private int mPreviousType;

    private PowerManager.WakeLock wakeLock;
    private VideoInputServiceConnection mServiceConnection;
    private IExternalVideoInputService mService;
    private SurfaceView remoteSurfaceView;


    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD |
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "motionDetection:keepAwake");
        wl.acquire(10000000);
        setContentView(R.layout.activity_usbcamera);
        ButterKnife.bind(this);
        initView();
        handler = new Handler(Looper.getMainLooper());

        try {
            Constant.ENGINE = RtcEngine.create(this, getString(R.string.agora_app_id), iRtcEngineEventHandler);
        } catch (Exception e) {
            e.printStackTrace();
        }
        mUVCCameraView = (CameraViewInterface) mUsbCameraView;
        mUVCCameraView.setCallback(this);

        mCameraHelper = UVCCameraHelper.getInstance();
        mCameraHelper.setDefaultFrameFormat(UVCCameraHelper.FRAME_FORMAT_MJPEG);
        mCameraHelper.initUSBMonitor(this, mUVCCameraView, listener);
        createToken();
    }

    private void createToken() {
//        String roomName = UserPreference.getUserName(this);
//        RoomRequest roomRequest = new RoomRequest(roomName, "1");
//        Call<RoomEntity> call = RetrofitClient.getInstance().getApi().createRoom(roomRequest);
//        call.enqueue(new Callback<RoomEntity>() {
//            @Override
//            public void onResponse(Call<RoomEntity> call, Response<RoomEntity> response) {
//                RoomEntity res = response.body();
//                String token = res.getToken();
//                if (!TextUtils.isEmpty(token)) {
//                    mChannel = res.getChannel();
//                    mToken = res.getToken();
//                    connect();
//                    Toast.makeText(USBCameraActivity2.this, "Kết nối thành công", Toast.LENGTH_LONG).show();
//                }
//            }
//
//            @Override
//            public void onFailure(Call<RoomEntity> call, Throwable t) {
//                Alert.showAlert(USBCameraActivity2.this, "Không thể kết nối");
//            }
//        });


    }

    private void connect() {
        mCameraHelper.setOnPreviewFrameListener(new AbstractUVCCameraHandler.OnPreViewResultListener() {
            @Override
            public void onPreviewResult(byte[] data) {
                mSource.getConsumer().consumeByteArrayFrame(data, MediaIO.PixelFormat.NV21.intValue(), 640, 480, 0, System.currentTimeMillis());

            }
        });


        ArrayList<String> mMissPermissions = new ArrayList<>();
        for (String permission : SplashActivity.REQUIRED_PERMISSION_LIST) {
            int result = ContextCompat.checkSelfPermission(this, permission);
            if (result != PackageManager.PERMISSION_GRANTED) {
                mMissPermissions.add(permission);
            }
        }
        if (mMissPermissions.isEmpty()) {
            joinChannel();
        } else {
            ActivityCompat.requestPermissions(this,
                    SplashActivity.REQUIRED_PERMISSION_LIST,
                    1);
        }
    }

    private void initView() {
        setSupportActionBar(mToolbar);
        String[] items = new String[]{"Chọn Chế độ", "Người xem", "Phát"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, items);
//        mMode.setAdapter(adapter);
//        mMode.setOnItemSelectedListener(mModeChangeListener);
        mSeekBrightness.setMax(100);
        mSeekBrightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (mCameraHelper != null && mCameraHelper.isCameraOpened()) {
                    mCameraHelper.setModelValue(UVCCameraHelper.MODE_BRIGHTNESS, progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });
        mSeekBrightness.setMax(100);
        mSeekBrightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (mCameraHelper != null && mCameraHelper.isCameraOpened()) {
                    mCameraHelper.setModelValue(UVCCameraHelper.MODE_BRIGHTNESS, progress);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });
    }

    private UVCCameraHelper.OnMyDevConnectListener listener = new UVCCameraHelper.OnMyDevConnectListener() {

        @Override
        public void onAttachDev(UsbDevice device) {
            // request open permission
            if (!isRequest) {
                isRequest = true;
                if (mCameraHelper != null) {
                    mCameraHelper.requestPermission(0);
                }
            }
        }

        @Override
        public void onDettachDev(UsbDevice device) {
            // close camera
            if (isRequest) {
                isRequest = false;
                mCameraHelper.closeCamera();
                showShortMsg(device.getDeviceName() + " is out");
            }
        }

        @Override
        public void onConnectDev(UsbDevice device, boolean isConnected) {

            mDevice = device;
            if (!isConnected) {
                showShortMsg("fail to connect,please check resolution params");
                isPreview = false;
            } else {
//                if (mMode.getSelectedItemPosition() != 2)
//                    mUsbCameraView.setVisibility(View.INVISIBLE);
                isPreview = true;
                showShortMsg("connecting");


                // initialize seekbar
                // need to wait UVCCamera initialize over
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Thread.sleep(2500);
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }
                        Looper.prepare();
                        if (mCameraHelper != null && mCameraHelper.isCameraOpened()) {
                            mSeekBrightness.setProgress(mCameraHelper.getModelValue(UVCCameraHelper.MODE_BRIGHTNESS));
                        }
                        Looper.loop();
                    }
                }).start();
                runOnUiThread(new Runnable() {

                    @Override
                    public void run() {

//                        mMode.setSelection(2);

                    }
                });

            }
        }

        @Override
        public void onDisConnectDev(UsbDevice device) {
            showShortMsg("disconnecting");
        }
    };

    private AdapterView.OnItemSelectedListener mModeChangeListener = new AdapterView.OnItemSelectedListener() {
        @Override
        public void onItemSelected(AdapterView<?> adapterView, View view, int i, long l) {
            fl_local.removeAllViews();
            if (i == 0) {
                ENGINE.setClientRole(IRtcEngineEventHandler.ClientRole.CLIENT_ROLE_AUDIENCE);
                fl_local.setVisibility(View.GONE);
            } else if (i == 1) {
                ENGINE.setClientRole(IRtcEngineEventHandler.ClientRole.CLIENT_ROLE_AUDIENCE);

                fl_local.setVisibility(View.VISIBLE);
                mIsHost = false;
                setRemotePreview();

            } else {
                pushVideo();
            }
        }

        @Override
        public void onNothingSelected(AdapterView<?> adapterView) {

        }

    };

    private void pushVideo() {
        ENGINE.setClientRole(IRtcEngineEventHandler.ClientRole.CLIENT_ROLE_BROADCASTER);

        fl_local.setVisibility(View.VISIBLE);
        mIsHost = true;
        bindVideoService();

        switchCamera();
    }


    private void hideAllView() {
        mNotFound.setVisibility(View.VISIBLE);
        mContent.setAlpha(0f);
        mNotFound.bringToFront();
        mToolbar.setVisibility(View.GONE);
    }

    private void openInformationPopup() {

        AlertDialog alertDialog = new AlertDialog.Builder(this).create(); //Read Update
        alertDialog.setTitle("Liên hệ");
        alertDialog.setMessage("Số điện thoại: 0915.131.168 - 0984.40.9999\nZalo: 0984.40.9999");



        alertDialog.show();
    }

    @Override
    protected void onStart() {
        super.onStart();
        // step.2 register USB event broadcast
        if (mCameraHelper != null) {
            mCameraHelper.registerUSB();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        // step.3 unregister USB event broadcast
        if (mCameraHelper != null) {
            mCameraHelper.unregisterUSB();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (wakeLock != null)
            wakeLock.release();

        FileUtils.releaseFile();
        // step.4 release uvc camera resources
        if (mCameraHelper != null) {
            mCameraHelper.release();
        }
    }

    private void showShortMsg(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    public USBMonitor getUSBMonitor() {
        return mCameraHelper.getUSBMonitor();
    }

    @Override
    public void onDialogResult(boolean canceled) {

    }

    public boolean isCameraOpened() {
        return mCameraHelper.isCameraOpened();
    }

    @Override
    public void onSurfaceCreated(CameraViewInterface view, Surface surface) {
        if (!isPreview && mCameraHelper.isCameraOpened()) {
            mCameraHelper.startPreview(mUVCCameraView);
            isPreview = true;
        }
    }

    @Override
    public void onSurfaceChanged(CameraViewInterface view, Surface surface, int width, int height) {

    }

    @Override
    public void onSurfaceDestroy(CameraViewInterface view, Surface surface) {
        if (isPreview && mCameraHelper.isCameraOpened()) {
            mCameraHelper.stopPreview();
            isPreview = false;
        }
    }


    private void joinChannel() {
        ENGINE.setDefaultAudioRoutetoSpeakerphone(false);
        ENGINE.muteAllRemoteVideoStreams(true);
        ENGINE.muteAllRemoteAudioStreams(true);
        ENGINE.setChannelProfile(Constants.CHANNEL_PROFILE_LIVE_BROADCASTING);
//        addLocalPreview();

        ENGINE.enableVideo();

        ENGINE.setVideoEncoderConfiguration(new VideoEncoderConfiguration(
                ((MyApplication) this.getApplication()).getGlobalSettings().getVideoEncodingDimensionObject(),
                VideoEncoderConfiguration.FRAME_RATE.valueOf(((MyApplication) this.getApplication()).getGlobalSettings().getVideoEncodingFrameRate()),
                DEFAULT_MIN_BITRATE,
                VideoEncoderConfiguration.ORIENTATION_MODE.valueOf(((MyApplication) this.getApplication()).getGlobalSettings().getVideoEncodingOrientation())
        ));
        /**Set up to play remote sound with receiver*/
        ENGINE.setDefaultAudioRoutetoSpeakerphone(false);
        ENGINE.setEnableSpeakerphone(false);
//        engine.setVideoSource(new AgoraDefaultSource());

        String accessToken = mToken;
        if (TextUtils.equals(accessToken, "") || TextUtils.equals(accessToken, "<#YOUR ACCESS TOKEN#>")) {
            accessToken = null;
        }
        ChannelMediaOptions option = new ChannelMediaOptions();
        option.autoSubscribeAudio = true;
        option.autoSubscribeVideo = true;
        int res = ENGINE.joinChannel(accessToken, mChannel, "Extra Optional Data", 0, option);
        if (res != 0) {
            showAlert(RtcEngine.getErrorDescription(Math.abs(res)));
            return;
        }

    }

    protected void showAlert(String message) {
//        Context context = getApplicationContext();
//        if (context == null) {
//            return;
//        }
//
//        new AlertDialog.Builder(context).setTitle("Tips").setMessage(message)
//                .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
//                .show();
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture surfaceTexture, int width, int height) {
        mSurfaceWidth = width;
        mSurfaceHeight = height;
        mEglCore = new EglCore();
        mDummySurface = mEglCore.createOffscreenSurface(1, 1);
        mEglCore.makeCurrent(mDummySurface);
        mPreviewTexture = GlUtil.createTextureObject(GLES11Ext.GL_TEXTURE_EXTERNAL_OES);
        mPreviewSurfaceTexture = new SurfaceTexture(mPreviewTexture);
        mPreviewSurfaceTexture.setOnFrameAvailableListener(this);
        mDrawSurface = mEglCore.createWindowSurface(surfaceTexture);
        mProgram = new ProgramTextureOES();
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture surfaceTexture, int i, int i1) {

    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture surfaceTexture) {
        return false;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture surfaceTexture) {

    }

    @Override
    public void onFrameAvailable(SurfaceTexture surfaceTexture) {

    }

    private final IRtcEngineEventHandler iRtcEngineEventHandler = new IRtcEngineEventHandler() {
        @Override
        public void onWarning(int warn) {
            Log.w(TAG, String.format("onWarning code %d message %s", warn, RtcEngine.getErrorDescription(warn)));
        }

        @Override
        public void onError(int err) {
            Log.e(TAG, String.format("onError code %d message %s", err, RtcEngine.getErrorDescription(err)));
        }

        @Override
        public void onLeaveChannel(RtcStats stats) {
            super.onLeaveChannel(stats);
        }

        @RequiresApi(api = Build.VERSION_CODES.M)
        @Override
        public void onJoinChannelSuccess(String channel, int uid, int elapsed) {
            Log.i(TAG, String.format("onJoinChannelSuccess channel %s uid %d", channel, uid));
        }

        @Override
        public void onRemoteAudioStateChanged(int uid, int state, int reason, int elapsed) {
            super.onRemoteAudioStateChanged(uid, state, reason, elapsed);
            Log.i(TAG, "onRemoteAudioStateChanged->" + uid);
            ENGINE.setupRemoteVideo(new VideoCanvas(remoteSurfaceView, RENDER_MODE_FIT, remoteUid));


        }

        @Override
        public void onRemoteVideoStateChanged(int uid, int state, int reason, int elapsed) {
            super.onRemoteVideoStateChanged(uid, state, reason, elapsed);
        }

        /**Occurs when a remote user (Communication)/host (Live Broadcast) joins the channel.
         * @param uid ID of the user whose audio state changes.
         * @param elapsed Time delay (ms) from the local user calling joinChannel/setClientRole
         *                until this callback is triggered.*/
        @Override
        public void onUserJoined(int uid, int elapsed) {
            super.onUserJoined(uid, elapsed);
            Log.i(TAG, "onUserJoined->" + uid);
            remoteUid = uid;
            showLongToast(String.format("user %d joined!", uid));
        }

        @Override
        public void onUserOffline(int uid, int reason) {
            Log.i(TAG, String.format("user %d offline! reason:%d", uid, reason));

        }
    };

    protected final void showLongToast(final String msg) {
//        handler.post(new Runnable() {
//            @Override
//            public void run() {
//
//                Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_LONG).show();
//            }
//        });
    }


    private void addLocalPreview() {
        SurfaceView surfaceView = RtcEngine.CreateRendererView(this);
        if (fl_local.getChildCount() > 0) {
            fl_local.removeAllViews();
        }
        // Add to the local container
        fl_local.addView(surfaceView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        surfaceView.setScaleX(-1);
        if (mIsHost)
            ENGINE.setupLocalVideo(new VideoCanvas(surfaceView, RENDER_MODE_FIT, 0));

    }

    public void switchCamera() {
//        int mode = mMode.getSelectedItemPosition();
//        if (mode != 2) return;
        switch (mCameraType) {
            case CAMERA_FRONT:
                setUpDeviceCamera();

                ENGINE.setCameraCapturerConfiguration(new CameraCapturerConfiguration
                        (CameraCapturerConfiguration.CD_1920x1080, CameraCapturerConfiguration.CAMERA_DIRECTION.CAMERA_FRONT));
                mPreviousType = CAMERA_FRONT;
                break;
            case CAMERA_BACK:
                setUpDeviceCamera();
                ENGINE.setCameraCapturerConfiguration(new CameraCapturerConfiguration
                        (CameraCapturerConfiguration.CD_1920x1080, CameraCapturerConfiguration.CAMERA_DIRECTION.CAMERA_REAR));
                mPreviousType = CAMERA_BACK;
                break;
            case CAMERA_USB:
                setUsbCamera();
                break;
        }

    }

    private void setUpDeviceCamera() {

        fl_local.setVisibility(View.VISIBLE);
        mUsbCameraView.setVisibility(View.GONE);
        if (mCameraType != mPreviousType) {
            ENGINE.switchCamera();
        }
        AgoraDefaultSource source = new AgoraDefaultSource();
        ENGINE.setVideoSource(source);
        addLocalPreview();

    }

    private void setUsbCamera() {
        fl_local.setVisibility(View.GONE);
        mUsbCameraView.setVisibility(View.VISIBLE);
        mSource = new AgoraVideoSource();

        ENGINE.setVideoSource(mSource);
    }

    public void stop(View view) {
        ENGINE.leaveChannel();
        this.finish();
    }

    private void setRemotePreview() {
        remoteSurfaceView = RtcEngine.CreateRendererView(this);
        remoteSurfaceView.setZOrderMediaOverlay(true);
        if (fl_local.getChildCount() > 0) {
            fl_local.removeAllViews();
        }
        fl_local.addView(remoteSurfaceView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        if (remoteUid != 0)
            ENGINE.setupRemoteVideo(new VideoCanvas(remoteSurfaceView, RENDER_MODE_FIT, remoteUid));
    }


    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_toobar, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.menu_front:
                mCameraType = CAMERA_FRONT;
                switchCamera();
                break;
            case R.id.menu_back:
                mCameraType = CAMERA_BACK;
                switchCamera();
                break;
//            case R.id.menu_usb:
//                mCameraType = CAMERA_USB;
//                switchCamera();
//                break;
//            case R.id.menu_hide:
//                hideAllView();
//                break;
//            case R.id.menu_info:
//                openInformationPopup();
//                break;
        }
        return true;
    }

    private void bindVideoService() {
        Intent intent = new Intent();
        intent.setClass(this, ExternalVideoInputService.class);
        mServiceConnection = new VideoInputServiceConnection();
        bindService(intent, mServiceConnection, Context.BIND_AUTO_CREATE);
    }

    private void unbindVideoService() {
        if (mServiceConnection != null) {
            this.unbindService(mServiceConnection);
            mServiceConnection = null;
        }
    }

    private class VideoInputServiceConnection implements ServiceConnection {
        @Override
        public void onServiceConnected(ComponentName componentName, IBinder iBinder) {
            mService = (IExternalVideoInputService) iBinder;
            /**Start the screen recording service of the system*/
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                MediaProjectionManager mpm = (MediaProjectionManager)
                        getSystemService(Context.MEDIA_PROJECTION_SERVICE);
                Intent intent = mpm.createScreenCaptureIntent();
                startActivityForResult(intent, PROJECTION_REQ_CODE);
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName componentName) {
            mService = null;
        }
    }

}

