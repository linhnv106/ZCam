package com.jiangdg.usbcamera.screens.ui.stream;

import static io.agora.api.component.Constant.ENGINE;
import static io.agora.rtc.video.VideoCanvas.RENDER_MODE_FIT;
import static io.agora.rtc.video.VideoEncoderConfiguration.DEFAULT_MIN_BITRATE;
import static io.agora.rtc.video.VideoEncoderConfiguration.VD_1280x720;
import static io.agora.rtc.video.VideoEncoderConfiguration.VD_640x480;
import static io.agora.rtc.video.VideoEncoderConfiguration.VD_960x720;

import android.app.ActivityManager;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.hardware.usb.UsbDevice;
import android.media.projection.MediaProjectionManager;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.opengl.EGLSurface;
import android.opengl.GLES11Ext;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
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
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.jiangdg.usbcamera.UVCCameraHelper;
import com.jiangdg.usbcamera.application.MyApplication;
import com.jiangdg.usbcamera.data.entity.RoomEntity;
import com.jiangdg.usbcamera.data.local.UserPreference;
import com.jiangdg.usbcamera.screens.ui.login.USBLoginActivity;
import com.jiangdg.usbcamera.utils.AgoraVideoRender;
import com.jiangdg.usbcamera.utils.AgoraVideoSource;
import com.jiangdg.usbcamera.utils.FileUtils;
import com.jiangdg.usbcamera.view.FlashLight;
import com.jiangdg.usbcamera.view.LoginActivity;
import com.jiangdg.usbcamera.view.SplashActivity;
import com.jiangdg.usbcamera.view.StreamActivity;
import com.mkapp.zcam.R;
import com.serenegiant.usb.CameraDialog;
import com.serenegiant.usb.Size;
import com.serenegiant.usb.USBMonitor;
import com.serenegiant.usb.UVCCamera;
import com.serenegiant.usb.common.AbstractUVCCameraHandler;
import com.serenegiant.usb.widget.CameraViewInterface;
import com.serenegiant.usb.widget.UVCCameraTextureView;


import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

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
import io.agora.rtc.models.ClientRoleOptions;
import io.agora.rtc.video.CameraCapturerConfiguration;
import io.agora.rtc.video.VideoCanvas;
import io.agora.rtc.video.VideoEncoderConfiguration;

public class USBStreamActivity extends AppCompatActivity implements CameraDialog.CameraDialogParent, CameraViewInterface.Callback, TextureView.SurfaceTextureListener, SurfaceTexture.OnFrameAvailableListener {
    private static final String TAG = "USBStreamActivity";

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

    @BindView(R.id.planets_spinner)
    public Spinner resolutionSpinner;

    @BindView(R.id.seekbar_contrast)
    public SeekBar mSeekContrast;
    @BindView(R.id.fl_local)
    public FrameLayout fl_local;

    @BindView(R.id.btnStart)
    public Button btnStart;
    @BindView(R.id.content)
    public RelativeLayout mContent;
    @BindView(R.id.not_found)
    public View mNotFound;
    @BindView(R.id.root)
    public View mRoot;
    @BindView(R.id.llayout_action)
    public LinearLayout actionLayout;
    @BindView(R.id.llayout_brightness)
    public LinearLayout brightness;
    @BindView(R.id.llayout_contrast)
    public LinearLayout contrast;
    @BindView(R.id.btnLogout)
    public Button btnLogout;
    @BindView(R.id.statusView)
    public Button statusView;
    @BindView(R.id.cameraHolderView)
    public FrameLayout cameraHolderView;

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

    private AgoraVideoSource mSource;
    private AgoraVideoRender mRender;
    protected Handler handler;
    private Boolean mIsHost = true;
    private int mCameraType = CAMERA_BACK;
    private SurfaceView surfaceView;
    private Size supportSize;
    private UsbDevice mDevice;
    private int remoteUid;
    private int mPreviousType;

    private PowerManager.WakeLock wakeLock;
    private VideoInputServiceConnection mServiceConnection;
    private IExternalVideoInputService mService;
    private SurfaceView remoteSurfaceView;
    private String userName = "";

    private FlashLight flashLight;
    FirebaseFirestore db;
    private Boolean isFlashOn = false;


    int retryCount = 0;
    private ListenerRegistration listenerRegistration;
    private ListenerRegistration listenerRegistrationStream;


    Long mBrightnessValue = 50L;
    Long mConstractValue = 50L;
    Long createdTime = 0L;

    RoomEntity channel;

    private int FRAME_FORMAT = UVCCamera.FRAME_FORMAT_MJPEG;
    ConnectivityManager connectivityManager;
    ConnectivityManager.NetworkCallback networkCallback;
    Boolean isConnectionLost = false;
    private BroadcastReceiver mBatInfoReceiver = new BroadcastReceiver(){
        @Override
        public void onReceive(Context ctxt, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            float batteryPct = level * 100 / (float)scale;
            updateBatteryLevel(batteryPct);
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD |
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON);
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "motionDetection:keepAwake");
        wl.acquire(10000000);
        setContentView(R.layout.activity_stream);
        ButterKnife.bind(this);
        userName = UserPreference.getUserName(this);
        FRAME_FORMAT = UserPreference.getUserCameraMode(this);
        String mode = UserPreference.getUserMode(this);
        connectivityManager = getSystemService(ConnectivityManager.class);
        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(Network network) {
                Log.e(TAG, "The default network is now: " + network);
            }

            @Override
            public void onLost(Network network) {
                Log.e(TAG, "The application no longer has a default network. The last default network was " + network);
            }

            @Override
            public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
                Log.e(TAG, "The default network changed capabilities: " + networkCapabilities);
                Boolean isWifi = networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
                Boolean isCellular = networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
                if (isWifi != isCellular && isConnectionLost ) {
                    connect();
                }

            }

            @Override
            public void onLinkPropertiesChanged(Network network, LinkProperties linkProperties) {
                Log.e(TAG, "The default network changed link properties: " + linkProperties);
            }
        };

        channel = ((MyApplication)this.getApplication()).channel;
        Log.e(TAG, " => " + channel + " mode: " + mode);
        if (!mode.equalsIgnoreCase("stream") || channel == null || channel.channelID.isEmpty()) {
            finish();
            return;
        }
        initView();
        flashLight = new FlashLight(this);
        handler = new Handler(Looper.getMainLooper());
        createdTime = 0L;

        db = FirebaseFirestore.getInstance();

        initAgora();
        this.registerReceiver(this.mBatInfoReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));


    }

    private void initAgora() {
        try {
            RtcEngine.destroy();
            Constant.ENGINE = RtcEngine.create(this, channel.getAppID(), iRtcEngineEventHandler);
            mUVCCameraView = (CameraViewInterface) mUsbCameraView;
            mUVCCameraView.setCallback(this);

            mCameraHelper = UVCCameraHelper.getInstance();
            mCameraHelper.setDefaultFrameFormat(FRAME_FORMAT);
            mCameraHelper.initUSBMonitor(this, mUVCCameraView, listener);
//            initResolution();
//            switchCamera();
            pushVideo();
            connect();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    private void forceLogout() {
        ENGINE.leaveChannel();
        createdTime = 0L;
        UserPreference.clear(this);

        Intent i = new Intent(USBStreamActivity.this, USBLoginActivity.class);
        startActivity(i);
        USBStreamActivity.this.finish();
    }
    private void forceReset() {
//        ENGINE.leaveChannel();
        createdTime = 0L;

        Intent i = new Intent(USBStreamActivity.this, USBLoginActivity.class);
        startActivity(i);
        USBStreamActivity.this.finish();
    }
    private void connect() {

        try {
            ENGINE.leaveChannel();
        }catch (Exception ex) {
            ex.printStackTrace();
        }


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
        Log.e("Linh","mMissPermissions:" + mMissPermissions.isEmpty() + "=>>>" + mMissPermissions);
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
//        mToolbar.setTitle("" + userName);
        getSupportActionBar().setTitle("" + userName);
        brightness.setVisibility(View.GONE);
        contrast.setVisibility(View.GONE);
        mSeekContrast.setVisibility(View.GONE);
        actionLayout.setVisibility(View.GONE);
        btnStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                boolean sentAppToBackground = moveTaskToBack(true);

                if(!sentAppToBackground){
                    Intent i = new Intent();
                    i.setAction(Intent.ACTION_MAIN);
                    i.addCategory(Intent.CATEGORY_HOME);
                    startActivity(i);
                }
            }
        });
        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(USBStreamActivity.this)
                        .setTitle("Đăng Xuất")
                        .setMessage("Bạn muốn đăng xuất tài khoản " + userName + "?")
                        .setPositiveButton(android.R.string.yes, new DialogInterface.OnClickListener() {

                            public void onClick(DialogInterface dialog, int whichButton) {
                                ENGINE.leaveChannel();
                                createdTime = 0L;
                                UserPreference.setUserCameraMode(USBStreamActivity.this, -1);
                                UserPreference.setUserMode(USBStreamActivity.this, "");

                                UserPreference.setUserToken(USBStreamActivity.this,"");
                                UserPreference.setUserPassword(USBStreamActivity.this,userName,"");
                                Intent i = new Intent(USBStreamActivity.this, USBLoginActivity.class);
                                startActivity(i);
                                USBStreamActivity.this.finish();
                            }})
                        .setNegativeButton(android.R.string.no, null).show();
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
                mDevice = null;

            }

        }

        @Override
        public void onConnectDev(UsbDevice device, boolean isConnected) {



//later
            mDevice = device;
            if (!isConnected) {
                showShortMsg("fail to connect,please check resolution params");
                isPreview = false;
            } else {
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
                            List<Size> supportedPreviewSizes = mCameraHelper.getSupportedPreviewSizes();
                            if (supportedPreviewSizes != null) {
                                supportedPreviewSizes.stream().sorted();

                            }
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    if (supportedPreviewSizes != null) {

                                        Size size = supportedPreviewSizes.get(0);
                                        if (size.width == VD_1280x720.width && size.height == VD_1280x720.height) {
                                            mCameraHelper.updateResolution(1280, 720);

                                        } else if (size.width == VD_960x720.width && size.height == VD_960x720.height) {
                                            mCameraHelper.updateResolution(960, 720);

                                        } else {
                                            mCameraHelper.updateResolution(640, 480);
                                        }
                                    } else {
                                        mCameraHelper.updateResolution(640, 480);

                                    }

                                    ((MyApplication) USBStreamActivity.this.getApplication()).getGlobalSettings().setVideoEncodingDimension("VD_640x480");
                                    ENGINE.setVideoEncoderConfiguration(new VideoEncoderConfiguration(
                                            ((MyApplication) USBStreamActivity.this.getApplication()).getGlobalSettings().getVideoEncodingDimensionObject(),
                                            VideoEncoderConfiguration.FRAME_RATE.valueOf(((MyApplication) USBStreamActivity.this.getApplication()).getGlobalSettings().getVideoEncodingFrameRate()),
                                            DEFAULT_MIN_BITRATE,
                                            VideoEncoderConfiguration.ORIENTATION_MODE.valueOf(((MyApplication) USBStreamActivity.this.getApplication()).getGlobalSettings().getVideoEncodingOrientation())
                                    ));

                                }
                            });
                            if (mConstractValue != null) {
                                mCameraHelper.setModelValue(UVCCameraHelper.MODE_CONTRAST, mConstractValue.intValue());
                            }
                            if (mBrightnessValue != null) {
                                mCameraHelper.setModelValue(UVCCameraHelper.MODE_BRIGHTNESS, mBrightnessValue.intValue());
                            }
                        }
                        Looper.loop();
                    }
                }).start();
                runOnUiThread(new Runnable() {

                    @Override
                    public void run() {
                        mUsbCameraView.setVisibility(View.VISIBLE);

                        cameraHolderView.setVisibility(View.GONE);
                        pushVideo();

                    }
                });

            }
        }

        @Override
        public void onDisConnectDev(UsbDevice device) {
            showShortMsg("disconnecting");
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    cameraHolderView.setVisibility(View.VISIBLE);
                    mUsbCameraView.setVisibility(View.GONE);

                }
            });

        }
    };
    private Boolean isDeviceLocked() {
        KeyguardManager myKM = (KeyguardManager) this.getSystemService(Context.KEYGUARD_SERVICE);
        if( myKM.inKeyguardRestrictedInputMode()) {
            //it is locked
            return true;
        } else {
            //it is not locked
            return false;
        }
    }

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
        ClientRoleOptions clientRoleOptions = new ClientRoleOptions();
        clientRoleOptions.audienceLatencyLevel = Constants.AUDIENCE_LATENCY_LEVEL_ULTRA_LOW_LATENCY;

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
    protected void onPause() {
        super.onPause();
        if (networkCallback != null && connectivityManager != null){
            connectivityManager.unregisterNetworkCallback(networkCallback);
        }
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (wakeLock != null)
            wakeLock.release();

//        if (ENGINE != null) {
        RtcEngine.destroy();

//        }
        FileUtils.releaseFile();
        if (listenerRegistration != null) {
            listenerRegistration.remove();
            listenerRegistration = null;
        }
        if (listenerRegistrationStream != null) {
            listenerRegistrationStream.remove();
            listenerRegistrationStream = null;
        }
        // step.4 release uvc camera resources
        if (mCameraHelper != null) {
            mCameraHelper.release();
        }
        if (mBatInfoReceiver != null) {
            try {
                unregisterReceiver(mBatInfoReceiver);
            } catch (Exception e) {
                Log.d(TAG, e.getLocalizedMessage());
            }
        }
        unbindVideoService();
    }
    private  void updateBatteryLevel(float batteryPct) {

        db.collection("streams").document(userName).update("batteryLevel",String.valueOf(batteryPct) + "%")
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void unused) {

                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (networkCallback != null && connectivityManager != null) {
            NetworkRequest request = new NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build();

            connectivityManager.registerNetworkCallback(request, networkCallback);
        }

        if (checkServiceRunning(ExternalVideoInputService.class)){
            pushVideo();
        } else {
        }
        if (listenerRegistrationStream != null) {
            listenerRegistrationStream.remove();
            listenerRegistrationStream = null;
        }
        listenerRegistrationStream = db.collection("streams")
                .document(userName)
                .addSnapshotListener(new EventListener<DocumentSnapshot>() {
                    @Override
                    public void onEvent(@Nullable DocumentSnapshot snapshot,
                                        @Nullable FirebaseFirestoreException e) {
                        if (e != null) {
                            Log.w(TAG, "Listen failed.", e);
                            return;
                        }

                        if (snapshot != null && snapshot.exists()) {
                            Log.d(TAG, "Current data: " + snapshot.getData());
                            Boolean vibrateShort = snapshot.getBoolean("vibrateShort");
                            Boolean vibrateLong = snapshot.getBoolean("vibrateLong");
                            Boolean vibrateShort2 = snapshot.getBoolean("vibrateShort2");
                            Boolean vibrateLong2 = snapshot.getBoolean("vibrateLong2");
                            Boolean isFlash = snapshot.getBoolean("isFlash");
                            Boolean forceResetStream = snapshot.getBoolean("forceResetStream");
                            if (isFlash != null) {
                                flashOn(isFlash);
                            }

                            if (vibrateShort != null) {
                                vibrateShort(vibrateShort);
                            }
                            if (vibrateLong != null) {

                                vibrateLong(vibrateLong);
                            }
                            if (vibrateShort2 != null) {
                                vibrateLong3(vibrateShort2);
                            }
                            if (vibrateLong2 != null) {

                                vibrateLong4(vibrateLong2);
                            }
                            if (forceResetStream != null && forceResetStream) {
                                try {
                                    ENGINE.leaveChannel();
                                }catch (Exception ex) {
                                    ex.printStackTrace();
                                }
                                forceReset();
                            }
                            mBrightnessValue = snapshot.getLong("brightness");
                            mConstractValue = snapshot.getLong("constract");
                            if (mCameraHelper != null && mCameraHelper.isCameraOpened()) {
                                if (mConstractValue != null) {
                                    mCameraHelper.setModelValue(UVCCameraHelper.MODE_CONTRAST, mConstractValue.intValue());
                                }
                                if (mBrightnessValue != null) {
                                    mCameraHelper.setModelValue(UVCCameraHelper.MODE_BRIGHTNESS, mBrightnessValue.intValue());
                                }

                            }
                        } else {
                            Log.d(TAG, "Current data: null");
                        }
                    }
                });


    }
    private void flashOn(Boolean  isFlash) {
        isFlashOn = isFlash;
        if (ENGINE != null) {
            ENGINE.setCameraTorchOn(isFlash);
        }
    }
    private void vibrateShort(Boolean vibrateShort) {
        if (vibrateShort == true) {
            Vibrator vibrator = (Vibrator)(getSystemService(Context.VIBRATOR_SERVICE));
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(500);
            }
        }
    }
    private void updateBrightness(int brighness, int contract) {


        String resolution = ((MyApplication) this.getApplication()).getGlobalSettings().getVideoEncodingDimension();

        Map<String, Object> city = new HashMap<>();
        city.put("vibrateShort", false);
        city.put("vibrateLong", false);
        city.put("vibrateShort2", false);
        city.put("vibrateLong2", false);
//        city.put("isFlash", true);
        city.put("brightness", brighness);
        city.put("constract", contract);
        city.put("resolution", resolution);

        db.collection("streams").document(userName)
                .set(city)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        Log.d(TAG, "DocumentSnapshot successfully written!");
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.w(TAG, "Error writing document", e);
                    }
                });
    }
    private void vibrateLong(Boolean vibrateLong) {
        if (vibrateLong == true) {
            vibrateShort(true);
            final Handler handler = new Handler(Looper.getMainLooper());
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    //Do something after 100ms
                    vibrateShort(true);

                }
            }, 1000);
        }
    }
    private void vibrateLong3(Boolean vibrateLong) {
        if (vibrateLong == true) {
            vibrateLong(true);
            final Handler handler = new Handler(Looper.getMainLooper());
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    //Do something after 100ms
                    vibrateShort(true);

                }
            }, 2000);
        }
    }
    private void vibrateLong4(Boolean vibrateLong) {
        if (vibrateLong == true) {
            vibrateLong3(true);
            final Handler handler = new Handler(Looper.getMainLooper());
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    //Do something after 100ms
                    vibrateShort(true);

                }
            }, 3000);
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
        //  ENGINE.setDefaultAudioRoutetoSpeakerphone(false);
        ENGINE.muteAllRemoteVideoStreams(true);
        ENGINE.muteAllRemoteAudioStreams(true);
//        ENGINE.disableAudio();
//        ENGINE.disableAudio();
        ENGINE.enableAudio();
        ENGINE.setChannelProfile(Constants.CHANNEL_PROFILE_COMMUNICATION);
//        ENGINE.setAudioProfile(Constants.CHANNEL_PROFILE_LIVE_BROADCASTING,0);
//        addLocalPreview();

        ENGINE.enableVideo();
        ENGINE.enableLocalVideo(true);
        ENGINE.enableLocalAudio(true);
        ENGINE.setVideoEncoderConfiguration(new VideoEncoderConfiguration(
                ((MyApplication) this.getApplication()).getGlobalSettings().getVideoEncodingDimensionObject(),
                VideoEncoderConfiguration.FRAME_RATE.valueOf(((MyApplication) this.getApplication()).getGlobalSettings().getVideoEncodingFrameRate()),
                DEFAULT_MIN_BITRATE,
                VideoEncoderConfiguration.ORIENTATION_MODE.valueOf(((MyApplication) this.getApplication()).getGlobalSettings().getVideoEncodingOrientation())
        ));
        /**Set up to play remote sound with receiver*/
        ENGINE.setEnableSpeakerphone(false);
        ENGINE.setDefaultAudioRoutetoSpeakerphone(false);
        ENGINE.adjustRecordingSignalVolume(10);


//        ENGINE.setVideoSource(new AgoraDefaultSource());
//        engine.setVideoSource(new AgoraDefaultSource());

        String accessToken = channel.token;
//        accessToken = "007eJxSYPjj8NPpxblaqwxRVdvSov1xR7MNr31YqrRy5ZPIFqGIg04KDKYGhskWpmkmSRYmxiamBgaJlkkmiWYWqRapiSlGZgZJtz3E0gT4GBh4Cp6yMjIwMrAwMDKA+ExgkhlMsoBJDobE5OT80rwSQwQLEAAA///eayL3";
        if (TextUtils.equals(accessToken, "") || TextUtils.equals(accessToken, "<#YOUR ACCESS TOKEN#>")) {
            accessToken = null;
        }
        ChannelMediaOptions option = new ChannelMediaOptions();
        option.autoSubscribeAudio = true;
        option.autoSubscribeVideo = true;
        Log.e(TAG," channel: " + channel.channelID + " appID"  + channel.appID);

        int res = ENGINE.joinChannel(accessToken, channel.channelID, "Extra Optional Data", 0, option);
        if (res != 0) {
            showAlert(RtcEngine.getErrorDescription(Math.abs(res)));
            return;
        }
//        pushVideo();


    }

    protected void showAlert(String message) {
    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture surfaceTexture, int width, int height) {
        Log.e("Linh","onSurfaceTextureAvailable");
        mEglCore = new EglCore();
        mDummySurface = mEglCore.createOffscreenSurface(1, 1);
        mEglCore.makeCurrent(mDummySurface);
        mPreviewTexture = GlUtil.createTextureObject(GLES11Ext.GL_TEXTURE_EXTERNAL_OES);
        mPreviewSurfaceTexture = new SurfaceTexture(mPreviewTexture);
        mPreviewSurfaceTexture.setOnFrameAvailableListener(this);
        mDrawSurface = mEglCore.createWindowSurface(surfaceTexture);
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
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    statusView.setVisibility(View.GONE);

                }
            });
            if (err == 18) {
                return;
            }
            if (err == 101 || err == 109 || err == 110){
                forceLogout();
                return;
            }
            if (retryCount < 3) {
                retryCount ++ ;
                ENGINE.leaveChannel();
                joinChannel();
            } else {
                startActivity(Intent.makeRestartActivityTask(getIntent().getComponent()));
            }
        }

        @Override
        public void onLeaveChannel(RtcStats stats) {
            super.onLeaveChannel(stats);
//            statusView.setVisibility(View.GONE);
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    statusView.setVisibility(View.GONE);

                }
            });
        }

        @Override
        public void onJoinChannelSuccess(String channel, int uid, int elapsed) {
            Log.i(TAG, String.format("onJoinChannelSuccess channel %s uid %d", channel, uid));
            retryCount = 0;
            isConnectionLost = false;
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    statusView.setVisibility(View.VISIBLE);

                }
            });
            Log.e("Linh","onJoinChannelSuccess: createdTime" +  createdTime);
        }

        @Override
        public void onRemoteAudioStateChanged(int uid, int state, int reason, int elapsed) {
            super.onRemoteAudioStateChanged(uid, state, reason, elapsed);
            Log.i(TAG, "onRemoteAudioStateChanged->" + reason  + "state: " +state);
            ENGINE.setupRemoteVideo(new VideoCanvas(remoteSurfaceView, RENDER_MODE_FIT, remoteUid));
        }

        @Override
        public void onRemoteVideoStateChanged(int uid, int state, int reason, int elapsed) {
            Log.i(TAG, "onRemoteVideoStateChanged->" + uid);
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
        }

        @Override
        public void onUserOffline(int uid, int reason) {
            Log.i(TAG, String.format("user %d offline! reason:%d", uid, reason));

        }

        @Override
        public void onConnectionStateChanged(int state, int reason) {
            super.onConnectionStateChanged(state, reason);
        }

        @Override
        public void onConnectionLost() {
            super.onConnectionLost();
            isConnectionLost = true;
            Log.e(TAG,"onConnectionLost");
        }
    };

    protected final void showLongToast(final String msg) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_LONG).show();

            }
        });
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
        switch (mCameraType) {
            case CAMERA_FRONT:
                setUpDeviceCamera();

                ENGINE.setCameraCapturerConfiguration(new CameraCapturerConfiguration
                        (CameraCapturerConfiguration.CD_640x480, CameraCapturerConfiguration.CAMERA_DIRECTION.CAMERA_FRONT));
                mPreviousType = CAMERA_FRONT;
                break;
            case CAMERA_BACK:
                setUpDeviceCamera();
                ENGINE.setCameraCapturerConfiguration(new CameraCapturerConfiguration
                        (CameraCapturerConfiguration.CD_640x480, CameraCapturerConfiguration.CAMERA_DIRECTION.CAMERA_REAR));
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
        mRender = new AgoraVideoRender(0, true);
        ENGINE.setLocalVideoRenderer(mRender);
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
        if (remoteUid != 0) {
            ENGINE.setupRemoteVideo(new VideoCanvas(remoteSurfaceView, RENDER_MODE_FIT, remoteUid));
        }
    }


    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
      //  getMenuInflater().inflate(R.menu.main_toobar, menu);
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
        }
        return true;
    }

    private void bindVideoService() {
        unbindVideoService();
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
    public boolean checkServiceRunning(Class<?> serviceClass){
        ActivityManager manager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        for (ActivityManager.RunningServiceInfo service : manager.getRunningServices(Integer.MAX_VALUE))
        {
            if (serviceClass.getName().equals(service.service.getClassName()))
            {
                return true;
            }
        }
        return false;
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
