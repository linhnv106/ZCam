package com.jiangdg.usbcamera.screens.ui.login;

import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatCheckBox;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;
import com.jiangdg.usbcamera.application.MyApplication;
import com.jiangdg.usbcamera.data.body.LoginRequest;
import com.jiangdg.usbcamera.data.body.RoomRequest;
import com.jiangdg.usbcamera.data.entity.ChannelEntity;
import com.jiangdg.usbcamera.data.entity.LoginEntity;
import com.jiangdg.usbcamera.data.entity.RoomEntity;
import com.jiangdg.usbcamera.data.entity.ViewerEntity;
import com.jiangdg.usbcamera.data.local.UserPreference;
import com.jiangdg.usbcamera.data.network.RetrofitClient;
import com.jiangdg.usbcamera.screens.ui.stream.USBStreamActivity;
import com.jiangdg.usbcamera.screens.ui.stream.ViewStreamActivity;
import com.jiangdg.usbcamera.utils.Alert;
import com.jiangdg.usbcamera.view.CameraConfirmationDialogFragment;
import com.jiangdg.usbcamera.view.CameraConfirmationDialogFragmentCallBack;
import com.jiangdg.usbcamera.view.LoginActivity;
import com.jiangdg.usbcamera.view.SplashActivity;
import com.jiangdg.usbcamera.view.StreamActivity;
import com.jiangdg.usbcamera.view.USBCameraActivity;
import com.mkapp.zcam.R;

import org.checkerframework.checker.nullness.qual.NonNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import butterknife.BindView;
import butterknife.ButterKnife;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class USBLoginActivity extends AppCompatActivity {

    private String TAG = "USBLoginActivity";


    @BindView(R.id.et_username)
    public EditText mUserName;

    @BindView(R.id.et_password)
    public EditText mPassword;

    @BindView(R.id.streamCheckBox)
    public AppCompatCheckBox streamCheckBox;
    @BindView(R.id.viewerCheckBox)
    public AppCompatCheckBox viewerCheckBox;
    @BindView(R.id.errorTv)
    public TextView errorTextView;

    ProgressDialog progressDialog;

    FirebaseFirestore db;
    String appId = "";
    String appCertificate = "";
    String chanel = "";
    int cameraFormat = -1;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.usbactivity_login);
        ButterKnife.bind(this);




        db = FirebaseFirestore.getInstance();
        cameraFormat = UserPreference.getUserCameraMode(this);
        streamCheckBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked){
                    viewerCheckBox.setChecked(false);
                    if (cameraFormat == -1) {

                        CameraConfirmationDialogFragment cameraConfirmationDialogFragment = new CameraConfirmationDialogFragment();
                        cameraConfirmationDialogFragment.callback = new CameraConfirmationDialogFragmentCallBack() {
                            @Override
                            public void onSelectedFormat(int i) {
                                cameraFormat = i;
                                UserPreference.setUserCameraMode(USBLoginActivity.this, cameraFormat);

                            }
                        };
                        cameraConfirmationDialogFragment.show(getSupportFragmentManager(), CameraConfirmationDialogFragment.TAG);

                    }

                } else {
                    cameraFormat = -1;
                    UserPreference.setUserCameraMode(USBLoginActivity.this, cameraFormat);
                }
            }
        });

        viewerCheckBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked){
                    streamCheckBox.setChecked(false);
                }
            }
        });

        checkPermissions();
        checkAppConfig();
        checkSavedUserData();



    }
    public void login(View view) {
        errorTextView.setVisibility(View.GONE);

        if(mUserName.getText().toString().isEmpty()) {
            loginError("Vui lòng nhập tên đăng nhập");
            return;
        }
        if(mPassword.getText().toString().isEmpty()) {
            loginError("Vui lòng nhập mật khẩu");
            return;
        }
        if (!streamCheckBox.isChecked() && !viewerCheckBox.isChecked()) {
            loginError("Vui lòng chọn chế độ Phát/Xem");
            return;
        }
        if (streamCheckBox.isChecked() == viewerCheckBox.isChecked()) {
            loginError("Vui lòng chọn chế độ Phát/Xem");
            return;
        }
        login(mUserName.getText().toString(),mPassword.getText().toString());
    }
    private void checkUserInfo(String userName) {
        DocumentReference docRef = db.collection("users").document(userName);

        Source source = Source.SERVER;

        docRef.get(source).addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
            @Override
            public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                if (task.isSuccessful()) {
                    // Document found in the offline cache
                    DocumentSnapshot document = task.getResult();
                    if (document == null) {
                        Log.d(TAG, "checkUserInfo data: user not found " + userName);
                        generateChannel(userName);
                        return;
                    }
                    Log.d(TAG, "checkUserInfo data: " + document.getData());

                    if (document.contains("channel")) {
                        chanel = document.getString("channel");
                    } else {
                        chanel = "";
                    }
                    if (chanel.isEmpty()) {
                        generateChannel(userName);
                    } else  {
                        generateChanelToken(userName, chanel);
                    }

                } else {
                    Log.d(TAG, "checkUserInfo failed: ", task.getException());
                }
            }
        });
    }

    private void generateChannel(String userName) {
        RoomRequest roomRequest = new RoomRequest(userName,"address",appId,appCertificate);
        Call<RoomEntity> call = RetrofitClient.getInstance().getApi().createRoom(roomRequest);
        call.enqueue(new Callback<RoomEntity>() {
            @Override
            public void onResponse(Call<RoomEntity> call, Response<RoomEntity> response) {
                Log.e(TAG,"createRoom: " + response.toString());
                RoomEntity res = response.body();
                if (res == null) {
                   loginError("Lỗi Chanel : Không thể kết nối tới server");
                    return;
                }
                saveChannel(userName,res.channelID);
                createChannelSuccess(res);
            }

            @Override
            public void onFailure(Call<RoomEntity> call, Throwable t) {
                loginError("Lỗi Chanel : Không thể kết nối tới server");

            }
        });
    }
    private void generateChanelToken(String userName, String channelName) {
        RoomRequest roomRequest = new RoomRequest(userName,"address",appId,appCertificate,channelName);
        Call<RoomEntity> call = RetrofitClient.getInstance().getApi().createRoomNew(roomRequest);
        call.enqueue(new Callback<RoomEntity>() {
            @Override
            public void onResponse(Call<RoomEntity> call, Response<RoomEntity> response) {
                Log.e(TAG,"get channel token for streamer: " + response.toString());
                RoomEntity res = response.body();
                if (res == null) {
                    loginError("Đã có lỗi xảy ra! Vui lòng thử lại.");
                    return;
                }
                String token = res.getToken();
                if (!TextUtils.isEmpty(token)) {
                    createChannelSuccess(res);
                } else  {
                    loginError("Đã có lỗi xảy ra! Vui lòng thử lại.");
                }
            }

            @Override
            public void onFailure(Call<RoomEntity> call, Throwable t) {
                loginError("Đã có lỗi xảy ra! Vui lòng thử lại.");
            }
        });
    }
    private void saveChannel(String userName, String channelName) {
        Map<String, Object> city = new HashMap<>();
        city.put("channel", channelName);

        db.collection("users").document(userName)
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


    private void createChannelSuccess(RoomEntity channel) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (progressDialog != null) {
                    progressDialog.dismiss();
                }

            }
        });

        ((MyApplication)this.getApplication()).channel = channel;
        Intent intent = new Intent(this, USBStreamActivity.class);
        startActivity(intent);
        finish();
        Log.e(TAG,"createChannelSuccess : " +channel);
    }

    private void checkAppConfig() {
        DocumentReference docRef = db.collection("config").document("agora");

        Source source = Source.SERVER;

        docRef.get(source).addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
            @Override
            public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                if (task.isSuccessful()) {
                    // Document found in the offline cache
                    DocumentSnapshot document = task.getResult();
                    Log.d(TAG, "Cached document data: " + document.getData());
                    if (document.contains("appID")) {
                        appId = document.getString("appID");
                    }
                    if (document.contains("appCertificate")) {
                        appCertificate = document.getString("appCertificate");
                    }
                } else {
                    Log.d(TAG, "Cached get failed: ", task.getException());
                }
            }
        });
    }

    private void loginSuccess(LoginEntity entity) {
        RetrofitClient.getInstance().setToken(entity.getToken());
        Log.d(TAG, "loginSuccess: " + entity.toString());
        saveUserData();
        if (entity.user.role.equalsIgnoreCase("Streamer")) {
            checkUserInfo(mUserName.getText().toString());
        } else {
            checkViewerUserInfo(mUserName.getText().toString(), entity);
        }

    }

    private void checkViewerUserInfo(String userName, LoginEntity entity) {
        DocumentReference docRef = db.collection("users").document(userName);

        Source source = Source.SERVER;

        docRef.get(source).addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
            @Override
            public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                if (task.isSuccessful()) {
                    // Document found in the offline cache
                    DocumentSnapshot document = task.getResult();
                    if (document == null) {
                        Log.d(TAG, "checkUserInfo data: user not found " + userName);
                        loginError("Nguồn phát chưa được bật.");
                        return;
                    }
                    Log.d(TAG, "checkUserInfo data: " + document.getData());

                    if (document.contains("channel")) {
                        chanel = document.getString("channel");
                    } else {
                        chanel = "";
                    }

                    if (chanel.isEmpty()) {
                        loginError("Nguồn phát chưa được bật.");
                    } else  {
                        generateViewerToken(entity);
                    }

                } else {
                    Log.d(TAG, "checkUserInfo failed: ", task.getException());
                    loginError("Nguồn phát chưa được bật.");
                }
            }
        });
    }
    private  void saveUserData() {
        String userName = mUserName.getText().toString();
        String password = mPassword.getText().toString();
        UserPreference.setUserName(USBLoginActivity.this, userName);
        UserPreference.setUserPassword(USBLoginActivity.this, userName, password);
        if (streamCheckBox.isChecked()) {
            UserPreference.setUserMode(USBLoginActivity.this, "stream");
        } else if (viewerCheckBox.isChecked())  {
            UserPreference.setUserMode(USBLoginActivity.this, "view");
        }
    }
    private  void checkSavedUserData() {
        String userName = UserPreference.getUserName(this);
        String password = UserPreference.getUserPassword(this, userName);
        String userMode = UserPreference.getUserMode(this);
        mPassword.setText(password);
        mUserName.setText(userName);
        streamCheckBox.setChecked(userMode.equalsIgnoreCase("stream"));
        viewerCheckBox.setChecked(userMode.equalsIgnoreCase("view"));
        hideKeyboard();
        if (!userName.isEmpty() && !password.isEmpty()) {

            final Handler handler = new Handler(Looper.getMainLooper());
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    login(userName, password);
                }
            }, 1000);
        }

    }

    private void getChannelSuccess(RoomEntity channel) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (progressDialog != null) {
                    progressDialog.dismiss();
                }

            }
        });

        ((MyApplication)this.getApplication()).channel = channel;
        Intent intent = new Intent(this, ViewStreamActivity.class);
        startActivity(intent);
        finish();
        Log.e(TAG,"getChannelSuccess : " +channel);
    }
    private void generateViewerToken(LoginEntity loginEntity) {
        String userid = loginEntity.user.id;
        Call<ViewerEntity> call = RetrofitClient.getInstance().getApi().getViewerToken(userid);
        call.enqueue(new Callback<ViewerEntity>() {
            @Override
            public void onResponse(Call<ViewerEntity> call, Response<ViewerEntity> response) {
                Log.e(TAG,"get channel token for viewwer: " + response.toString());
                ViewerEntity res = response.body();
                if (res == null) {
                    loginError("Lỗi kết nối");
                    return;
                }
                RoomEntity entity = new RoomEntity(res.getChannelName(),res.name, res.token,res.appId);
                getChannelSuccess(entity);
            }

            @Override
            public void onFailure(Call<ViewerEntity> call, Throwable t) {

                loginError("Lỗi kết nối");

            }
        });
    }
    private void loginError(String message) {
        UserPreference.clear(this);
        runOnUiThread(new Runnable() {

            @Override
            public void run() {
                if (progressDialog != null) {
                    progressDialog.dismiss();
                }
                errorTextView.setVisibility(View.VISIBLE);
                errorTextView.setText(message);
            }
        });

        //Alert.showAlert(USBLoginActivity.this, "Đăng nhập không thành công");
    }

    private void login(String userName ,String password) {
        hideKeyboard();
        Boolean isStreamer = streamCheckBox.isChecked();
        Boolean isViewer = viewerCheckBox.isChecked();

        String email = userName + "@streamer.com";

        if (!isStreamer) {
            email = userName + "@viewer.com";
        }
        if (progressDialog != null){
            progressDialog.dismiss();
        }
        progressDialog = ProgressDialog.show(this,"Đăng nhập","Vui lòng đợi...");
        progressDialog.show();
        Call<LoginEntity> call = RetrofitClient.getInstance().getApi()
                .login(new LoginRequest(email, password));
        call.enqueue(new Callback<LoginEntity>() {
            @Override
            public void onResponse(Call<LoginEntity> call, Response<LoginEntity> response) {

                LoginEntity entity = response.body();
                if (entity != null) {
                    if (entity.user.getStatus().equalsIgnoreCase("active")) {
                        loginSuccess(entity);
                    } else {
                        loginError("Tài khoản đã hết hạn sử dụng. Vui lòng liên hệ hỗ trợ.");
                    }
                } else {
                    loginError("Đăng nhập không thành công.");
                }
            }

            @Override
            public void onFailure(Call<LoginEntity> call, Throwable t) {
                loginError("Đăng nhập không thành công.");
            }
        });
    }

    private  Boolean checkPermissions() {
        ArrayList<String> mMissPermissions = new ArrayList<>();
        for (String permission : SplashActivity.REQUIRED_PERMISSION_LIST) {
            int result = ContextCompat.checkSelfPermission(this, permission);
            if (result != PackageManager.PERMISSION_GRANTED) {
                mMissPermissions.add(permission);
            }
        }
        Log.e("Linh","mMissPermissions:" + mMissPermissions.isEmpty() + "=>>>" + mMissPermissions);
        if (mMissPermissions.isEmpty()) {
            return true;
        } else {
            ActivityCompat.requestPermissions(this,
                    SplashActivity.REQUIRED_PERMISSION_LIST,
                    1);
            return false;
        }
    }
    public  void hideKeyboard() {
        View view = getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

}
