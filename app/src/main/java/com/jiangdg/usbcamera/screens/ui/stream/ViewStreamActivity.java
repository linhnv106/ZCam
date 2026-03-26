package com.jiangdg.usbcamera.screens.ui.stream;

import static io.agora.api.component.Constant.ENGINE;
import static io.agora.rtc.IRtcEngineEventHandler.ClientRole.CLIENT_ROLE_AUDIENCE;
import static io.agora.rtc.video.VideoCanvas.RENDER_MODE_FIT;
import static io.agora.rtc.video.VideoEncoderConfiguration.DEFAULT_MIN_BITRATE;

import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.hardware.usb.UsbDevice;
import android.net.Uri;
import android.opengl.EGLSurface;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.Surface;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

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
import com.jiangdg.usbcamera.utils.AgoraVideoRender;
import com.jiangdg.usbcamera.utils.AgoraVideoSource;
import com.jiangdg.usbcamera.utils.FileUtils;
import com.jiangdg.usbcamera.utils.OnTouchVideoTexttureListener;
import com.jiangdg.usbcamera.utils.ZoomOnTouchListeners;
import com.jiangdg.usbcamera.view.GLRendererThread;
import com.jiangdg.usbcamera.view.SettingDialogFragment;
import com.jiangdg.usbcamera.view.SettingDialogInterface;
import com.mkapp.zcam.R;
import com.serenegiant.usb.CameraDialog;
import com.serenegiant.usb.Size;
import com.serenegiant.usb.USBMonitor;
import com.serenegiant.usb.widget.CameraViewInterface;
import com.serenegiant.usb.widget.UVCCameraTextureView;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import butterknife.BindView;
import butterknife.ButterKnife;
import io.agora.advancedvideo.externvideosource.IExternalVideoInputService;
import io.agora.api.component.Constant;
import io.agora.api.component.gles.ProgramTextureOES;
import io.agora.rtc.Constants;
import io.agora.rtc.IRtcEngineEventHandler;
import io.agora.rtc.RtcEngine;
import io.agora.rtc.gdp.EglCore;
import io.agora.rtc.mediaio.AgoraDefaultSource;
import io.agora.rtc.models.ChannelMediaOptions;
import io.agora.rtc.models.ClientRoleOptions;
import io.agora.rtc.video.VideoCanvas;
import io.agora.rtc.video.VideoEncoderConfiguration;


public class ViewStreamActivity extends AppCompatActivity implements CameraDialog.CameraDialogParent, CameraViewInterface.Callback, TextureView.SurfaceTextureListener, SurfaceTexture.OnFrameAvailableListener {
    private static final String TAG = "ViewStreamActivity";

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
    @BindView(R.id.seekbar_contrast)
    public SeekBar mSeekContrast;

    @BindView(R.id.fl_local)
    public FrameLayout fl_local;

    @BindView(R.id.content)
    public RelativeLayout mContent;
    @BindView(R.id.not_found)
    public View mNotFound;
    @BindView(R.id.root)
    public View mRoot;
    @BindView(R.id.btnStart)
    public Button btnStart;

    @BindView(R.id.btnReset)
    public ImageButton btnReset;
    @BindView(R.id.btnReset2)
    public ImageButton btnReset2;
    @BindView(R.id.btnVibrate1)
    public Button btnVibrate1;
    @BindView(R.id.btnVibrate2)
    public Button btnVibrate2;

    @BindView(R.id.btnVibrate3)
    public Button btnVibrate3;
    @BindView(R.id.btnVibrate4)
    public Button btnVibrate4;
    @BindView(R.id.btnFlash)
    public ImageButton btnFlash;
    @BindView(R.id.btnSpeaker)
    public ImageButton btnSpeaker;

    @BindView(R.id.btnFlash2)
    public ImageButton btnFlash2;
    @BindView(R.id.btnSpeaker2)
    public ImageButton btnSpeaker2;
    @BindView(R.id.llayout_action2)
    public LinearLayout action2LL;

    @BindView(R.id.btnOrientation)
    public ImageButton btnOrientation;
    @BindView(R.id.btnTakePhoto)
    public ImageButton btnTakePhoto;
    @BindView(R.id.btnRecord)
    public ImageButton btnRecord;

    @BindView(R.id.screenShootIv)
    public ImageView screenShootIv;
    @BindView(R.id.batteryLevelText)
    public TextView batteryLevelText;

    @BindView(R.id.bottomLL)
    public LinearLayout bottomLL;
    private UVCCameraHelper mCameraHelper;
    private CameraViewInterface mUVCCameraView;
    private AlertDialog mDialog;
    @BindView(R.id.btnLogout)
    public ImageButton btnLogout;
    @BindView(R.id.btnLogout2)
    public ImageButton btnLogout2;

    @BindView(R.id.streamStatus)
    public  TextView streamStatusView;
    private boolean isRequest;
    private boolean isPreview;

//    private int mPreviewTexture;
//    private SurfaceTexture mPreviewSurfaceTexture;
//    private EglCore mEglCore;
//    private EGLSurface mDummySurface;
//    private EGLSurface mDrawSurface;
//    private int mFacing = Camera.CameraInfo.CAMERA_FACING_FRONT;
//    private boolean mPreviewing = false;
//    private int mSurfaceWidth;
//    private int mSurfaceHeight;
//    private boolean mTextureDestroyed;
//    private ProgramTextureOES mProgram;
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
    private Uri imageUri;
    private int userState = 0;

    private IExternalVideoInputService mService;
    private TextureView remoteSurfaceView;

    FirebaseFirestore db;
    private String userName = "";
    private Boolean isFlashOn = false;

    private Boolean forceResetStream = false;

    private Boolean shouldShowBottomView = true;


    Boolean wbEnabled = false;
    private ListenerRegistration listenerRegistration;
    private ListenerRegistration listenerRegistrationStream;


    private  float currentRotation = 0;
    private Boolean isMicOn = true;
    private  Boolean isVibreateOn = false;
    RoomEntity channel;

    private GLRendererThread renderThread;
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
        db = FirebaseFirestore.getInstance();
        userName = UserPreference.getUserName(this);
        Log.e("userName", "-> "+ userName);
        channel = ((MyApplication)this.getApplication()).channel;


        listenerRegistrationStream =  db.collection("streams")
                .document(userName)
                .addSnapshotListener(new EventListener<DocumentSnapshot>() {
                    @Override
                    public void onEvent(@Nullable DocumentSnapshot snapshot,
                                        @Nullable FirebaseFirestoreException e) {
                        if (e != null) {
                            Log.w(TAG, "Listen failed.", e);
                            return;
                        }
                        Log.e("Linh","listenerRegistrationStream ->" + userName);

                        if (snapshot != null && snapshot.exists()) {
                            Log.d(TAG, "Current data: " + snapshot.getData());
                            Boolean vibrateShort = snapshot.getBoolean("vibrateShort");
                            Boolean vibrateLong = snapshot.getBoolean("vibrateLong");
                            Boolean isFlash = snapshot.getBoolean("flash");
                            String resolution = snapshot.getString("resolution");
                            String batteryLevel = snapshot.getString("batteryLevel");
                            if (batteryLevel != null ) {
                                updateBatteryText(batteryLevel);
                            }
                            ((MyApplication) ViewStreamActivity.this.getApplication()).getGlobalSettings().setVideoEncodingDimension(resolution);

                            Long brightness = snapshot.getLong("brightness");
                            Long constract = snapshot.getLong("constract");
//                            if (mCameraHelper != null && mCameraHelper.isCameraOpened()) {
                            if (constract != null) {
                                mSeekContrast.setProgress(constract.intValue());
                            }
                            if (brightness != null) {
                                mSeekBrightness.setProgress(brightness.intValue());

                            }

                        } else {
                            Log.d(TAG, "Current data: null");
                        }
                    }
                });
        initAgora();
    }




    private void updateBatteryText(String batteryLevel ) {
        batteryLevelText.setText("Pin : " +batteryLevel);
    }

    private void  initAgora() {
        try {
            Constant.ENGINE = RtcEngine.create(this, channel.getAppID(), iRtcEngineEventHandler);
        } catch (Exception e) {
            e.printStackTrace();
        }
        initView();
        handler = new Handler(Looper.getMainLooper());
        connect();

    }


    private void connect() {

        joinChannel();
    }
    private String generateDeviceIdentifier() {
        String uniqueDevicePseudoID = "35" +
                Build.BOARD.length() % 10 +
                Build.BRAND.length() % 10 +
                Build.DEVICE.length() % 10 +
                Build.DISPLAY.length() % 10 +
                Build.HOST.length() % 10 +
                Build.ID.length() % 10 +
                Build.MANUFACTURER.length() % 10 +
                Build.MODEL.length() % 10 +
                Build.PRODUCT.length() % 10 +
                Build.TAGS.length() % 10 +
                Build.TYPE.length() % 10 +
                Build.USER.length() % 10;

        String serial = Build.getRadioVersion();
        String uuid = new UUID(uniqueDevicePseudoID.hashCode(), serial.hashCode()).toString();
        Log.e("DeviceIdentifier ", "\nDeviceIdentifier uuid is : " + uuid);
        return uuid;
    }



    private void initView() {
        setSupportActionBar(mToolbar);
        getSupportActionBar().setTitle("" + userName);
        btnSpeaker.setOnClickListener(new View.OnClickListener(){

            @Override
            public void onClick(View v) {

                updateBlackWhite();
            }
        });
        btnSpeaker2.setOnClickListener(new View.OnClickListener(){

            @Override
            public void onClick(View v) {
                updateBlackWhite();

            }
        });
        btnOrientation.setOnClickListener(new View.OnClickListener(){

            @Override
            public void onClick(View v) {
                Boolean test = true;
                currentRotation = currentRotation + 90;
                if (currentRotation == 360) {
                    currentRotation = 0;
                }
                remoteSurfaceView.setRotation(currentRotation);

                if (test) {
                    return;
                }

                int orientation = getResources().getConfiguration().orientation;
                if (orientation == Configuration.ORIENTATION_PORTRAIT) {
                    // code for portrait mode
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);

                    bottomLL.setVisibility(View.GONE);
//                    mToolbar.setBackgroundColor(getResources().getColor(android.R.color.transparent));
                    mToolbar.setVisibility(View.GONE);

                    bottomLL.setBackgroundColor(getResources().getColor(android.R.color.transparent));
                    btnLogout2.setVisibility(View.VISIBLE);
                    btnReset2.setVisibility(View.VISIBLE);
                    btnSpeaker2.setVisibility(View.GONE);
                    btnFlash2.setVisibility(View.GONE);
                } else {
                    // code for landscape mode
                    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                    mToolbar.setBackgroundColor(getResources().getColor(R.color.colorPrimary));
                    mToolbar.setVisibility(View.VISIBLE);
                    btnLogout2.setVisibility(View.INVISIBLE);
                    btnReset2.setVisibility(View.INVISIBLE);
                    bottomLL.setVisibility(View.VISIBLE);
                    bottomLL.setBackgroundColor(getResources().getColor(R.color.colorPrimary));
                    btnSpeaker2.setVisibility(View.VISIBLE);
                    btnFlash2.setVisibility(View.VISIBLE);

                }
            }
        });
        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                openSettings();

            }
        });
        btnLogout2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSettings();
            }
        });



        ClientRoleOptions clientRoleOptions = new ClientRoleOptions();
        clientRoleOptions.audienceLatencyLevel = Constants.AUDIENCE_LATENCY_LEVEL_ULTRA_LOW_LATENCY;
        ENGINE.setClientRole(CLIENT_ROLE_AUDIENCE, clientRoleOptions);

        fl_local.setVisibility(View.VISIBLE);
        mIsHost = false;
        setRemotePreview();
        mSeekBrightness.setProgress(50);
        mSeekBrightness.setMax(100);
        mSeekBrightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (mCameraHelper != null && mCameraHelper.isCameraOpened()) {
//                    mCameraHelper.setModelValue(UVCCameraHelper.MODE_BRIGHTNESS, progress);
                }

            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                Log.e("Linh","onStopTrackingTouch: " + seekBar.getProgress());
                updateBrightness(seekBar.getProgress());

            }
        });
        mSeekContrast.setVisibility(View.VISIBLE);
        mSeekBrightness.setVisibility(View.VISIBLE);
        mSeekContrast.setMax(100);
        mSeekContrast.setProgress(50);
        mSeekContrast.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {

            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                updateContract(seekBar.getProgress());

            }
        });
        btnStart.setText("Leave");

        btnStart.setOnClickListener(new View.OnClickListener(){

            @Override
            public void onClick(View view) {
                ENGINE.leaveChannel();
                ViewStreamActivity.this.finish();
            }
        });

        btnReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLongToast("Reconnecting...");
                forceResetStream = true;
                updateFunc(false,false,false,false,isFlashOn);

//                ENGINE.leaveChannel();
                final Handler handler = new Handler(Looper.getMainLooper());
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        forceResetStream = false;
                        resetFunc();

                    }
                }, 1000);
            }
        });
        btnReset2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                forceResetStream = true;
                updateFunc(false,false,false,false,isFlashOn);
                showLongToast("Reconnecting...");
                ENGINE.leaveChannel();
                final Handler handler = new Handler(Looper.getMainLooper());
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        //Do something after 100ms
                        forceResetStream = false;

                        joinChannel();
                        resetFunc();

                    }
                }, 1000);
            }
        });
        btnVibrate1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updateVibrateShort();
            }
        });
        btnVibrate2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updateVibrateLong();

            }
        });
        btnVibrate3.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updateVibrateShort2();
            }
        });
        btnVibrate4.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updateVibrateLong2();

            }
        });
        btnFlash.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                updateFlash();
            }
        });
        btnFlash2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                updateFlash();
            }
        });

        screenShootIv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (imageUri!= null) {
                    Intent galleryIntent = new Intent(Intent.ACTION_VIEW, android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                    galleryIntent.setDataAndType(imageUri, "image/*");
                    galleryIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(galleryIntent);
                }
            }
        });
        btnTakePhoto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLongToast("Lưu ảnh...");

                Bitmap bm =    remoteSurfaceView.getBitmap();
                screenShootIv.setImageBitmap(bm);
                ExecutorService executor = Executors.newSingleThreadExecutor();
                Handler handler = new Handler(Looper.getMainLooper());

                executor.execute(() -> {
                    //Background work here
                    imageUri =  saveImage(bm);
                    handler.post(() -> {
                        //UI Thread work here
                    });
                });
            }
        });

    }

    private  void openSettings() {
        SettingDialogFragment dialogFragment = new SettingDialogFragment();
        dialogFragment.setMicOn(isMicOn);
        dialogFragment.setVibrateOn(isVibreateOn);
        dialogFragment.setCallback(new SettingDialogInterface() {
            @Override
            public void onSettingMic(boolean enable) {
                isMicOn = enable;
                if (enable) {
                    ENGINE.enableAudio();
                    ENGINE.setDefaultAudioRoutetoSpeakerphone(true);
                    ENGINE.setEnableSpeakerphone(true);
                } else {
                    ENGINE.disableAudio();
                    ENGINE.setDefaultAudioRoutetoSpeakerphone(false);
                    ENGINE.setEnableSpeakerphone(false);

                }

            }

            @Override
            public void onSettingVibrate(boolean enable) {
                isVibreateOn = enable;
                if (enable) {
                    btnVibrate3.setVisibility(View.VISIBLE);
                    btnVibrate4.setVisibility(View.VISIBLE);
                } else {
                    btnVibrate3.setVisibility(View.GONE);
                    btnVibrate4.setVisibility(View.GONE);
                }

            }

            @Override
            public void onSettingLogout() {
                dialogFragment.dismiss();
                doLogout();

            }
        });
        dialogFragment.show(getSupportFragmentManager(),SettingDialogFragment.Companion.getTAG());
//                                confirmViewerLoginFragment.show(getSupportFragmentManager(), CameraConfirmationDialogFragment.TAG);

    }
    private void doLogout() {
        new AlertDialog.Builder(ViewStreamActivity.this)
                .setTitle("Đăng Xuất")
                .setMessage("Bạn muốn đăng xuất tài khoản " + userName + "?")
                .setPositiveButton(android.R.string.yes, new DialogInterface.OnClickListener() {

                    public void onClick(DialogInterface dialog, int whichButton) {
                        ENGINE.leaveChannel();
                        UserPreference.clear(ViewStreamActivity.this);
                        ViewStreamActivity.this.finishAffinity();

//                        USBCameraActivity.this.finishAndRemoveTask();

                    }})
                .setNegativeButton(android.R.string.no, null).show();
    }

    private void updateSpeaker() {
        ENGINE.setEnableSpeakerphone(!ENGINE.isSpeakerphoneEnabled());
        if (ENGINE.isSpeakerphoneEnabled()) {
            btnSpeaker.setImageDrawable(getDrawable(R.drawable.baseline_volume_up_24));
            btnSpeaker2.setImageDrawable(getDrawable(R.drawable.baseline_volume_up_24));

        } else {
            btnSpeaker.setImageDrawable(getDrawable(R.drawable.baseline_volume_off_24));
            btnSpeaker2.setImageDrawable(getDrawable(R.drawable.baseline_volume_up_24));


        }
    }
    private void updateBlackWhite() {
//        ENGINE.setEnableSpeakerphone(!ENGINE.isSpeakerphoneEnabled());
        wbEnabled = !wbEnabled;
//        btnSpeaker.setForegroundTintMode(PorterDuff.Mode.SRC_IN);
        if (wbEnabled) {
            btnSpeaker.setImageDrawable(getDrawable(R.drawable.baseline_filter_b_and_w_24));
            btnSpeaker2.setImageDrawable(getDrawable(R.drawable.baseline_filter_b_and_w_24));
            final Paint grayscalePaint = new Paint();

            ColorMatrix cm = new ColorMatrix();
            cm.setSaturation(0);
            grayscalePaint.setColorFilter(new ColorMatrixColorFilter(cm));
            remoteSurfaceView.setLayerType(View.LAYER_TYPE_HARDWARE,grayscalePaint);

        } else {
            btnSpeaker.setImageDrawable(getDrawable(R.drawable.baseline_filter_b_and_w_24_off));
            btnSpeaker2.setImageDrawable(getDrawable(R.drawable.baseline_filter_b_and_w_24_off));

            remoteSurfaceView.setLayerType(View.LAYER_TYPE_NONE,null);

        }
        changeFilter();
    }

    private void changeFilter() {

        // Example: Increase Brightness and Contrast
        float brightness = (float) ((mSeekBrightness.getProgress() - 50 ) * 2.1); // Range: -255 to 255

        float contrast = (float) (mSeekContrast.getProgress() + 10) * 0.05f;   // Range: 0.0 to 10.0 (1.0 is default)


        ColorFilter filter = setContrastAndBrightness(contrast,brightness);
        final Paint grayscalePaint = new Paint();

        grayscalePaint.setColorFilter(filter);

        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                remoteSurfaceView.setLayerType(View.LAYER_TYPE_SOFTWARE,grayscalePaint);
//               remoteSurfaceView.setLayerPaint(grayscalePaint);

            }
        });



    }

    private ColorFilter setContrastAndBrightness(float contrast, float brightness) {
        ColorMatrix masterMatrix = new ColorMatrix();

        // 2. Apply Black and White (Saturation 0)
        if (wbEnabled) {
            ColorMatrix bwMatrix = new ColorMatrix();
            bwMatrix.setSaturation(0); // Sets matrix to standard luma grayscale
            masterMatrix.postConcat(bwMatrix);
        }

        // 3. Apply Contrast and Brightness
        // Formula: [Scale * Color] + [Brightness Offset + Contrast Translation]
        float contrastTranslate = (-0.5f * contrast + 0.5f) * 255f;
        float totalOffset = brightness + contrastTranslate;

        float[] contrastBrightnessArray = {
                contrast, 0, 0, 0, totalOffset, // Red
                0, contrast, 0, 0, totalOffset, // Green
                0, 0, contrast, 0, totalOffset, // Blue
                0, 0, 0, 1, 0                   // Alpha
        };

        masterMatrix.postConcat(new ColorMatrix(contrastBrightnessArray));
        return new ColorMatrixColorFilter(masterMatrix);
    }
    private Uri saveImage(Bitmap bitmap) {
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            ContentValues values = contentValues();
            values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/" + getString(R.string.app_name));
            values.put(MediaStore.Images.Media.IS_PENDING, true);

            Uri uri = this.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri != null) {
                try {
                    saveImageToStream(bitmap, this.getContentResolver().openOutputStream(uri));
                    values.put(MediaStore.Images.Media.IS_PENDING, false);
                    this.getContentResolver().update(uri, values, null, null);
                } catch (FileNotFoundException e) {
                    e.printStackTrace();
                }

            }
            return uri;
        } else {
            File directory = new File(Environment.getExternalStorageDirectory().toString() + '/' + getString(R.string.app_name));

            if (!directory.exists()) {
                directory.mkdirs();
            }
            String fileName = System.currentTimeMillis() + ".png";
            File file = new File(directory, fileName);
            try {
                saveImageToStream(bitmap, new FileOutputStream(file));
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DATA, file.getAbsolutePath());
                this.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                return Uri.fromFile(file);
            } catch (FileNotFoundException e) {
                e.printStackTrace();
            }

            return null;
        }
    }

    private ContentValues contentValues() {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(MediaStore.Images.Media.DATE_ADDED, System.currentTimeMillis() / 1000);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            values.put(MediaStore.Images.Media.DATE_TAKEN, System.currentTimeMillis());
        }
        return values;
    }

    private void saveImageToStream(Bitmap bitmap, OutputStream outputStream) {
        if (outputStream != null) {
            try {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream);
                outputStream.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void updateVibrateShort(){
        Vibrator vibrator = (Vibrator)(getSystemService(Context.VIBRATOR_SERVICE));
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vibrator.vibrate(500);
        }

        updateFunc(true,false,false,false,isFlashOn);
        resetFunc();

    }
    private  void updateVibrateLong() {
        Vibrator vibrator = (Vibrator)(getSystemService(Context.VIBRATOR_SERVICE));
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vibrator.vibrate(500);
        }
        updateFunc(false,true,false,false,isFlashOn);
        resetFunc();

    }
    private void updateVibrateShort2(){
        Vibrator vibrator = (Vibrator)(getSystemService(Context.VIBRATOR_SERVICE));
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vibrator.vibrate(500);
        }

        updateFunc(false,false,true,false,isFlashOn);
        resetFunc();

    }
    private  void updateVibrateLong2() {
        Vibrator vibrator = (Vibrator)(getSystemService(Context.VIBRATOR_SERVICE));
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vibrator.vibrate(500);
        }
        updateFunc(false,false,false,true,false);
        resetFunc();

    }
    private void updateFlash() {
        isFlashOn = !isFlashOn;
        updateFunc(false,false,false,false, isFlashOn);
        if (isFlashOn) {
            btnFlash.setImageDrawable(getDrawable(R.drawable.baseline_online_bolt_24));
            btnFlash2.setImageDrawable(getDrawable(R.drawable.baseline_online_bolt_24));

        } else {
            btnFlash.setImageDrawable(getDrawable(R.drawable.baseline_offline_bolt_24));
            btnFlash2.setImageDrawable(getDrawable(R.drawable.baseline_offline_bolt_24));

        }
//        resetFunc();

    }
    private void resetFunc() {
        final Handler handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                //Do something after 100ms
                updateFunc(false,false,false,false,isFlashOn);

            }
        }, 1000);
    }

    private void updateFunc(Boolean vibrate1, Boolean vibrate2,Boolean vibrate3, Boolean vibrate4, Boolean flash) {
        Map<String, Object> city = new HashMap<>();
        Log.e("Linh","updateFunc");
        city.put("vibrateShort", vibrate1);
        city.put("vibrateLong", vibrate2);
        city.put("vibrateShort2", vibrate3);
        city.put("vibrateLong2", vibrate4);
        city.put("isFlash", flash);
        city.put("brightness", mSeekBrightness.getProgress());
        city.put("constract", mSeekContrast.getProgress());
        city.put("forceResetStream",forceResetStream);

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

    private void updateBrightness(int brighness) {
        //changeFilter();
        db.collection("streams").document(userName)
                .update("brightness", brighness)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        Log.d(TAG, "DocumentSnapshot successfully written!");
                    }
                }).addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.w(TAG, "Error writing document", e);
                    }
                });
    }
    private void updateContract(int contract) {
       // changeFilter();
        db.collection("streams").document(userName)
                .update("constract", contract)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        Log.d(TAG, "DocumentSnapshot successfully written!");
                    }
                }).addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.w(TAG, "Error writing document", e);
                    }
                });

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

        if (listenerRegistration != null) {
            listenerRegistration.remove();
            listenerRegistration = null;
        }
        if (listenerRegistrationStream != null) {
            listenerRegistrationStream.remove();
            listenerRegistrationStream = null;
        }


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
        try {
            ENGINE.leaveChannel();
        }catch ( Exception ex) {
            ex.printStackTrace();
        }

        ENGINE.setDefaultAudioRoutetoSpeakerphone(true);
        ENGINE.muteAllRemoteVideoStreams(true);
        ENGINE.muteAllRemoteAudioStreams(true);
        ENGINE.setChannelProfile(Constants.CHANNEL_PROFILE_COMMUNICATION);
//        addLocalPreview();
//        ENGINE.disableAudio();


//        ENGINE.disableVideo();



        ENGINE.enableVideo();
        ENGINE.enableAudio();
        ENGINE.enableLocalVideo(false);
        ENGINE.enableLocalAudio(false);
        ENGINE.setVideoEncoderConfiguration(new VideoEncoderConfiguration(
                ((MyApplication) this.getApplication()).getGlobalSettings().getVideoEncodingDimensionObject(),
                VideoEncoderConfiguration.FRAME_RATE.valueOf(((MyApplication) this.getApplication()).getGlobalSettings().getVideoEncodingFrameRate()),
                DEFAULT_MIN_BITRATE,
                VideoEncoderConfiguration.ORIENTATION_MODE.valueOf(((MyApplication) this.getApplication()).getGlobalSettings().getVideoEncodingOrientation())
        ));
        /**Set up to play remote sound with receiver*/
        ENGINE.setDefaultAudioRoutetoSpeakerphone(true);
        ENGINE.setEnableSpeakerphone(true);

//        ENGINE.setVideoSource(new AgoraDefaultSource());
//        engine.setVideoSource(new AgoraDefaultSource());

        String accessToken = channel.token;
        if (TextUtils.equals(accessToken, "") || TextUtils.equals(accessToken, "<#YOUR ACCESS TOKEN#>")) {
            accessToken = null;
        }
        ChannelMediaOptions option = new ChannelMediaOptions();
        option.autoSubscribeAudio = true;
        option.autoSubscribeVideo = true;
        String deviceId = generateDeviceIdentifier();
        int randomInt = (int)(Math.random() * 101);
        int res = ENGINE.joinChannel(accessToken, channel.channelID, "Extra Optional Data", randomInt, option);
        if (res != 0) {
            showAlert(RtcEngine.getErrorDescription(Math.abs(res)));
            return;
        }

    }

    protected void showAlert(String message) {

    }

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture surfaceTexture, int width, int height) {
        Log.e("Linh","onSurfaceTextureAvailable");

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

        streamStatusView.setVisibility(View.GONE);
    }

    private final IRtcEngineEventHandler iRtcEngineEventHandler = new IRtcEngineEventHandler() {
        @Override
        public void onWarning(int warn) {
            Log.w(TAG, String.format("onWarning code %d message %s", warn, RtcEngine.getErrorDescription(warn)));
        }

        @Override
        public void onError(int err) {
            Log.e(TAG, String.format("onError code %d message %s", err, RtcEngine.getErrorDescription(err)));
            if (err == 101 || err == 109 || err == 110){
                //doLogout();
                try {
                    ENGINE.leaveChannel();
                } catch (Exception e) {
                    e.printStackTrace();
                }
                UserPreference.clear(ViewStreamActivity.this);
                ViewStreamActivity.this.finishAffinity();
            }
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
            Log.i(TAG, "onRemoteVideoStateChanged->" + reason);
            userState = reason;

            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (reason == 7){
                        streamStatusView.setVisibility(View.VISIBLE);
                    } else {
                        streamStatusView.setVisibility(View.GONE);

                    }

                }
            });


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

            // showLongToast(String.format("user %s joined!", userName));
            ENGINE.setupRemoteVideo(new VideoCanvas(remoteSurfaceView, RENDER_MODE_FIT, remoteUid));

        }

        @Override
        public void onUserOffline(int uid, int reason) {
            Log.i(TAG, String.format("user %d offline! reason:%d", uid, reason));
//            ENGINE.setupRemoteVideo(new VideoCanvas(remoteSurfaceView, RENDER_MODE_FIT, remoteUid));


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

//        surfaceView.setOnTouchListener( new ZoomOnTouchListeners(this, surfaceView));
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
        remoteSurfaceView = RtcEngine.CreateTextureView(this);



//        remoteSurfaceView.setLayerPaint(Paint.);
//        remoteSurfaceView.setForegroundTintMode(PorterDuff.Mode.DARKEN);
//        remoteSurfaceView.setSurfaceTextureListener(this);

        ZoomOnTouchListeners zoomOnTouchListeners = new ZoomOnTouchListeners(this, remoteSurfaceView);
        zoomOnTouchListeners.onTouchVideoTexttureListener  = new OnTouchVideoTexttureListener() {
            @Override
            public void onTouchView() {
                int orientation = getResources().getConfiguration().orientation;
                if (orientation == Configuration.ORIENTATION_LANDSCAPE){
                    shouldShowBottomView = bottomLL.getVisibility() == View.GONE;
                    if (shouldShowBottomView) {
                        bottomLL.setVisibility(View.VISIBLE);
                        mToolbar.setVisibility(View.GONE);
                        action2LL.setVisibility(View.VISIBLE);
//                        mToolbar.setBackgroundColor(getResources().getColor(android.R.color.transparent));
                    } else {
                        bottomLL.setVisibility(View.GONE);
                        mToolbar.setVisibility(View.GONE);
                        action2LL.setVisibility(View.VISIBLE);

                    }
                }
            }
        };
        remoteSurfaceView.setOnTouchListener(zoomOnTouchListeners);
//        remoteSurfaceView.setZOrderMediaOverlay(true);
        if (fl_local.getChildCount() > 0) {
            fl_local.removeAllViews();
        }

        fl_local.addView(remoteSurfaceView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        if (remoteUid != 0) {
            ENGINE.setupRemoteVideo(new VideoCanvas(remoteSurfaceView, RENDER_MODE_FIT, remoteUid));
//            AgoraMediaPlayerKit agoraMediaPlayerKit = new AgoraMediaPlayerKit(this);
//            RtcChannelPublishHelper rtcChannelPublishHelper = RtcChannelPublishHelper.getInstance();
////
//            rtcChannelPublishHelper.attachPlayerToRtc(agoraMediaPlayerKit,ENGINE);

        }
    }


//    @Override
//    public boolean onCreateOptionsMenu(Menu menu) {
//        getMenuInflater().inflate(R.menu.main_toobar, menu);
//        return true;
//    }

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

        }
        return true;
    }

}