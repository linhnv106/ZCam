package com.jiangdg.usbcamera.view;



import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.graphics.SurfaceTexture;
import android.hardware.Camera;
import android.hardware.usb.UsbDevice;
import android.media.projection.MediaProjectionManager;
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
import android.view.MenuItem;
import android.view.Surface;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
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
import com.jiangdg.usbcamera.application.MyApplication;
import com.jiangdg.usbcamera.data.body.RoomRequest;
import com.jiangdg.usbcamera.data.entity.RoomEntity;
import com.jiangdg.usbcamera.data.local.UserPreference;
import com.jiangdg.usbcamera.data.network.RetrofitClient;
import com.jiangdg.usbcamera.utils.AgoraVideoRender;
import com.jiangdg.usbcamera.utils.AgoraVideoSource;
import com.jiangdg.usbcamera.utils.Alert;
import com.jiangdg.usbcamera.utils.ExternalVideoInputService;


import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

import butterknife.BindView;
import butterknife.ButterKnife;

import io.agora.rtc2.ClientRoleOptions;
import io.agora.rtc2.Constants;
import io.agora.rtc2.IRtcEngineEventHandler;
import io.agora.rtc2.RtcEngine;
import io.agora.rtc2.internal.gdp.EglCore;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StreamActivity extends AppCompatActivity  {
    private static final String TAG = "DUCNT";

    private static final int CAMERA_FRONT = 1;
    private static final int CAMERA_BACK = 2;
    private static final int CAMERA_USB = 3;
    private static final int PROJECTION_REQ_CODE = 1 << 2;

    @BindView(R.id.camera_view)
    public ImageView mUsbCameraView;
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
    private String userName = "";

    private FlashLight flashLight;
    FirebaseFirestore db;
    private Boolean isFlashOn = false;

    private String appId = "";
    private String appCertificate = "";

    int retryCount = 0;
    private ListenerRegistration listenerRegistration;
    private ListenerRegistration listenerRegistrationStream;


    Long mBrightnessValue = 50L;
    Long mConstractValue = 50L;
    Long createdTime = 0L;
    private String mChannelLocal = "";
    private String mTokenLocal = "";
    private Boolean mForceNewSteam = true;

    private HttpURLConnection connection;

    boolean connected = false;
    BufferedInputStream bis = null;
    FileOutputStream fos = null;
    String stream_url = "";

    private BroadcastReceiver mBatInfoReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context ctxt, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            float batteryPct = level * 100 / (float) scale;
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
        userName = getIntent().getStringExtra("account");
        userName = UserPreference.getUserName(this);
        String mode = UserPreference.getUserMode(this);
        String token = UserPreference.getUserToken(this);

        if (!mode.equalsIgnoreCase("stream") || token.isEmpty()) {
            finish();
            return;
        }
        //FRAME_FORMAT = 0;

        initView();
        flashLight = new FlashLight(this);
        handler = new Handler(Looper.getMainLooper());
        mForceNewSteam = true;
        createdTime = 0L;


        db = FirebaseFirestore.getInstance();


        appId = UserPreference.getUserAppId(this);
        appCertificate = UserPreference.getAppCertId(this);

        initAgora();

        String deviceId = UserPreference.getUserDeviceId(this);

        db.collection("users").document(userName).update("deviceId", deviceId)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void unused) {

                    }
                });

        listenerRegistration = db.collection("users")
                .document(userName)
                .addSnapshotListener(new EventListener<DocumentSnapshot>() {
                    @Override
                    public void onEvent(@Nullable DocumentSnapshot snapshot,
                                        @Nullable FirebaseFirestoreException e) {
                        if (e != null) {
                            Log.w(TAG, "Listen failed.", e);
                            forceLogout();
                            return;
                        }

                        if (snapshot != null && snapshot.exists()) {
                            Log.d(TAG, "Current data: " + snapshot.getData());

                            mChannelLocal = snapshot.getString("channel");
                            mTokenLocal = snapshot.getString("token");

                            if (mChannelLocal == null || mChannelLocal.isEmpty()) {
                                createToken();
                            } else {
                                createStreamerToken(mChannelLocal);
                            }


                        } else {
                            Log.d(TAG, "Current data: null");
                            // forceLogout();
                            createToken();

                        }
                    }
                });


        this.registerReceiver(this.mBatInfoReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));


    }

    private void initAgora() {


    }


    private void createToken() {

        String token = UserPreference.getUserToken(this);

        if (appId.isEmpty() || appCertificate.isEmpty() || token.isEmpty()) {
            return;
        }
        RetrofitClient.getInstance().setToken(token);

        RoomRequest roomRequest = new RoomRequest(userName, "address", appId, appCertificate);
        Call<RoomEntity> call = RetrofitClient.getInstance().getApi().createRoom(roomRequest);
        call.enqueue(new Callback<RoomEntity>() {
            @Override
            public void onResponse(Call<RoomEntity> call, Response<RoomEntity> response) {
                Log.e("StreamActivity", "createRoom: " + response.toString());
                RoomEntity res = response.body();
                if (res == null) {
                    if (mChannelLocal != null && mTokenLocal != null) {
                        mChannel = mChannelLocal;
                        mToken = mTokenLocal;
                        connect();
                    }
                    return;

                }
                String token = res.getToken();
                if (!TextUtils.isEmpty(token)) {
                    mChannel = res.getChannelID();
                    mToken = res.getToken();
                    mForceNewSteam = false;
                    connect();

                    Toast.makeText(StreamActivity.this, "Kết nối thành công", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<RoomEntity> call, Throwable t) {

                Alert.showAlert(StreamActivity.this, "Không thể kết nối");
                forceLogout();

            }
        });


    }

    private void createStreamerToken(String channelName) {
        String token = UserPreference.getUserToken(this);
        RetrofitClient.getInstance().setToken(token);

        RoomRequest roomRequest = new RoomRequest(userName, "address", appId, appCertificate, channelName);
        Call<RoomEntity> call = RetrofitClient.getInstance().getApi().createRoomNew(roomRequest);
        call.enqueue(new Callback<RoomEntity>() {
            @Override
            public void onResponse(Call<RoomEntity> call, Response<RoomEntity> response) {
                Log.e("StreamActivity", "get channel token for streamer: " + response.toString());
                RoomEntity res = response.body();
                if (res == null) {
                    Alert.showAlert(StreamActivity.this, "Lỗi kết nối");
                    return;
                }
                String token = res.getToken();
//                mForceNewSteam = false;
                if (!TextUtils.isEmpty(token)) {
                    mChannel = res.getChannelID();
                    mToken = res.getToken();
                    connect();
                } else {
                    Alert.showAlert(StreamActivity.this, "Lỗi kết nối");
                }
            }

            @Override
            public void onFailure(Call<RoomEntity> call, Throwable t) {

                Alert.showAlert(StreamActivity.this, "Không thể kết nối");

            }
        });

    }

    private void forceLogout() {
        createdTime = 0L;
        UserPreference.setUserMode(StreamActivity.this, "");
        UserPreference.setUserName(StreamActivity.this, "");
        UserPreference.setUserToken(StreamActivity.this, "");
        UserPreference.setUserDeviceId(StreamActivity.this, "");
        UserPreference.setForceLogoutMode(StreamActivity.this, true);

        Intent i = new Intent(StreamActivity.this, LoginActivity.class);
        startActivity(i);
        StreamActivity.this.finish();
    }

    private void connect() {

        joinChannel();

    }

    private void pushStream() {
        stream_url = "http://192.168.1.12:81/stream";
        if (connected) {
            // Disconnect
            connection.disconnect();
            statusView.setVisibility(View.VISIBLE);
//            connectButton.setText("ON ");
            connected = false;

        } else {
            // Connect
            Thread thread = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        URL url = new URL(stream_url);
                        try {

                            //http parametros
                            connection = (HttpURLConnection) url.openConnection();
                            connection.setRequestMethod("GET");
                            connection.setConnectTimeout(1000 * 5);
                            connection.setReadTimeout(1000 * 5);
                            connection.setDoInput(true);
                            connection.connect();

                            if (connection.getResponseCode() == 200) {
                                //se a conexão for bem sucedida tratar stream video

                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
//                                        connectButton.setText("OFF");
                                        statusView.setVisibility(View.GONE);
                                    }
                                });

                                connected = true;
                                Log.d("TAG", "Connected to server.");
                                InputStream in = connection.getInputStream();
                                InputStreamReader isr = new InputStreamReader(in);
                                BufferedReader br = new BufferedReader(isr);

                                String data;
                                int len;
                                byte[] buffer;

                                while ((data = br.readLine()) != null) {
                                    if (data.contains("Content-Type:")) {
                                        data = br.readLine();
                                        len = Integer.parseInt(data.split(":")[1].trim());
                                        bis = new BufferedInputStream(in);
                                        buffer = new byte[len];

                                        int t = 0;
                                        while (t < len) {
                                            t += bis.read(buffer, t, len - t);
                                        }


//                                        Bytes2ImageFile(buffer, getExternalFilesDir(Environment.DIRECTORY_PICTURES) + "/0A.jpg");
//                                        final Bitmap bitmap = BitmapFactory.decodeFile(getExternalFilesDir(Environment.DIRECTORY_PICTURES) + "/0A.jpg");
//                                        runOnUiThread(new Runnable() {
//                                            @Override
//                                            public void run() {
//                                                //connectButton.setText("OFF");
//                                                mUsbCameraView.setImageBitmap(bitmap);
//                                            }
//                                        });
                                    }
                                }

                            }


                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    } catch (MalformedURLException e) {
                        e.printStackTrace();
                    } finally {
                        try {
                            if (bis != null) {
                                bis.close();
                            }

                            if (fos != null) {
                                fos.close();
                            }

                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                }
            });
            thread.start();
        }

    }

    private void Bytes2ImageFile(byte[] bytes, String fileName) {
        try {
            File file = new File(fileName);
            FileOutputStream fos = new FileOutputStream(file);
            fos.write(bytes, 0, bytes.length);
            fos.flush();
            fos.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void initView() {
        setSupportActionBar(mToolbar);
        mToolbar.setTitle("" + userName);
        getSupportActionBar().setTitle("" + userName);
        brightness.setVisibility(View.GONE);
        contrast.setVisibility(View.GONE);
        mSeekContrast.setVisibility(View.GONE);
        actionLayout.setVisibility(View.GONE);
        btnStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                boolean sentAppToBackground = moveTaskToBack(true);

                if (!sentAppToBackground) {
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

                pushStream();
                new AlertDialog.Builder(StreamActivity.this)
                        .setTitle("Thoát")
                        .setMessage("Bạn muốn đăng xuất tài khoản " + userName + "?")
                        .setIcon(android.R.drawable.ic_dialog_alert)
                        .setPositiveButton(android.R.string.yes, new DialogInterface.OnClickListener() {

                            public void onClick(DialogInterface dialog, int whichButton) {
                                createdTime = 0L;

                                UserPreference.setUserToken(StreamActivity.this, "");
                                Intent i = new Intent(StreamActivity.this, LoginActivity.class);
                                startActivity(i);
                                StreamActivity.this.finish();

                            }
                        })
                        .setNegativeButton(android.R.string.no, null).show();
            }
        });

    }


    private void pushVideo() {

    }


    private void hideAllView() {
        mNotFound.setVisibility(View.VISIBLE);
        mContent.setAlpha(0f);
        mNotFound.bringToFront();
        mToolbar.setVisibility(View.GONE);
    }

    @Override
    protected void onStart() {
        super.onStart();

    }

    @Override
    protected void onStop() {
        super.onStop();

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (wakeLock != null)
            wakeLock.release();

        if (listenerRegistration != null) {
            listenerRegistration.remove();
            listenerRegistration = null;
        }
        if (listenerRegistrationStream != null) {
            listenerRegistrationStream.remove();
            listenerRegistrationStream = null;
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

    private void updateBatteryLevel(float batteryPct) {

        db.collection("streams").document(userName).update("batteryLevel", String.valueOf(batteryPct) + "%")
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void unused) {

                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
//        if (checkServiceRunning(ExternalVideoInputService.class)) {
//            pushVideo();
//        } else {
//
//        }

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
//                                try {
//                                    ENGINE.leaveChannel();
//                                } catch (Exception ex) {
//                                    ex.printStackTrace();
//                                }
                                recreate();
                            }
                            mBrightnessValue = snapshot.getLong("brightness");
                            mConstractValue = snapshot.getLong("constract");

                        } else {
                            Log.d(TAG, "Current data: null");
                        }
                    }
                });


    }

    private void flashOn(Boolean isFlash) {
        isFlashOn = isFlash;

        if (flashLight.hasFlashLightFeature()) {
            if (isFlash == true) {
                flashLight.turnOn();
            } else {
                flashLight.turnOff();
            }
        }
    }

    private void vibrateShort(Boolean vibrateShort) {
        if (vibrateShort == true) {
//            pushVideo();

            Vibrator vibrator = (Vibrator) (getSystemService(Context.VIBRATOR_SERVICE));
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




    private void joinChannel() {


    }

    protected void showAlert(String message) {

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
            if (err == 101 || err == 109 || err == 110) {
                forceLogout();
                return;
            }
            if (retryCount < 3) {
                retryCount++;
//                ENGINE.leaveChannel();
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

        @RequiresApi(api = Build.VERSION_CODES.M)
        @Override
        public void onJoinChannelSuccess(String channel, int uid, int elapsed) {
            Log.i(TAG, String.format("onJoinChannelSuccess channel %s uid %d", channel, uid));
            retryCount = 0;

            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    statusView.setVisibility(View.VISIBLE);

                }
            });
            listenerRegistration.remove();
            Log.e("Linh", "onJoinChannelSuccess: createdTime" + createdTime);


            if (mChannelLocal == null || mChannelLocal.isEmpty()) {
                db.collection("users").document(userName).update("channel", channel)
                        .addOnSuccessListener(new OnSuccessListener<Void>() {
                            @Override
                            public void onSuccess(Void unused) {

                            }
                        });
            }

        }

        @Override
        public void onRemoteAudioStateChanged(int uid, int state, int reason, int elapsed) {
            super.onRemoteAudioStateChanged(uid, state, reason, elapsed);
            Log.i(TAG, "onRemoteAudioStateChanged->" + reason + "state: " + state);
//            ENGINE.setupRemoteVideo(new VideoCanvas(remoteSurfaceView, RENDER_MODE_FIT, remoteUid));
        }

        @Override
        public void onRemoteVideoStateChanged(int uid, int state, int reason, int elapsed) {
            Log.i(TAG, "onRemoteVideoStateChanged->" + uid);
//            super.onRemoteVideoStateChanged(uid, state, reason, elapsed);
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
            //showLongToast(String.format("user %s joined!", userName));
        }

        @Override
        public void onUserOffline(int uid, int reason) {
            Log.i(TAG, String.format("user %d offline! reason:%d", uid, reason));

        }
    };

    protected final void showLongToast(final String msg) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_LONG).show();

            }
        });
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

    }

    private void setUpDeviceCamera() {


    }

    private void setUsbCamera() {
//
    }

    public void stop(View view) {

    }

    private void setRemotePreview() {

    }


//    @Override
//    public boolean onCreateOptionsMenu(Menu menu) {
//        getMenuInflater().inflate(R.menu.main_toobar, menu);
//        return true;
//    }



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

    public boolean checkServiceRunning(Class<?> serviceClass) {
        ActivityManager manager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        for (ActivityManager.RunningServiceInfo service : manager.getRunningServices(Integer.MAX_VALUE)) {
            if (serviceClass.getName().equals(service.service.getClassName())) {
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
