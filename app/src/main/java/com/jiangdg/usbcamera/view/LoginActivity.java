package com.jiangdg.usbcamera.view;

import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatCheckBox;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.installations.FirebaseInstallations;
import com.jiangdg.usbcamera.data.body.LoginRequest;
import com.jiangdg.usbcamera.data.entity.LoginEntity;
import com.jiangdg.usbcamera.data.local.UserPreference;
import com.jiangdg.usbcamera.data.network.RetrofitClient;
import com.jiangdg.usbcamera.utils.Alert;
import com.mkapp.zcam.R;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import butterknife.BindView;
import butterknife.ButterKnife;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {
    private static final String TAG = "LoginActivity";

    @BindView(R.id.et_username)
    public EditText mUserName;

    @BindView(R.id.et_password)
    public EditText mPassword;

    @BindView(R.id.streamCheckBox)
    public AppCompatCheckBox streamCheckBox;
    @BindView(R.id.viewerCheckBox)
    public AppCompatCheckBox viewerCheckBox;
    FirebaseFirestore db;
    int i = 21;

    private String deviceInstallId = "";
    private int cameraFormat = 1;
    ListenerRegistration listenerRegistration;
    ListenerRegistration listenerConfigRegistration;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = FirebaseFirestore.getInstance();
        FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(false) // Disable disk persistence
                .build();
        db.setFirestoreSettings(settings);
        setContentView(R.layout.activity_login);
        ButterKnife.bind(this);
        Boolean isForceLogout = UserPreference.getForceLogoutMode(this);
        String mode = UserPreference.getUserMode(this);


        if (mode.equalsIgnoreCase("stream")) {
            streamCheckBox.setChecked(true);

        } else  if (mode.equalsIgnoreCase("view")) {
            viewerCheckBox.setChecked(true);
        }

        checkAppConfig();
        if ( isForceLogout) {
            String userName = UserPreference.getUserName(this);
            String password = UserPreference.getUserPassword(this, userName);
            addAccount(userName,password);
            UserPreference.setForceLogoutMode(this, false);

        }



        deviceInstallId = generateDeviceIdentifier();



        mUserName.setText("");

        streamCheckBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked){
                    viewerCheckBox.setChecked(false);
                    cameraFormat = 1;
                    UserPreference.setUserCameraMode(LoginActivity.this,cameraFormat);
                    /*
                    CameraConfirmationDialogFragment cameraConfirmationDialogFragment = new CameraConfirmationDialogFragment();
                    cameraConfirmationDialogFragment.callback = new CameraConfirmationDialogFragmentCallBack() {
                        @Override
                        public void onSelectedFormat(int i) {
                            cameraFormat = i;
                            UserPreference.setUserCameraMode(LoginActivity.this,cameraFormat);

                        }
                    };
                    cameraConfirmationDialogFragment.show(getSupportFragmentManager(), CameraConfirmationDialogFragment.TAG);

                     */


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
//            joinChannel();
            return true;
        } else {
            ActivityCompat.requestPermissions(this,
                    SplashActivity.REQUIRED_PERMISSION_LIST,
                    1);
            return false;
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }

    private void checkLoggedInUser() {
        String userName = UserPreference.getUserName(this);
        String mode = UserPreference.getUserMode(this);
        String token = UserPreference.getUserToken(this);

        String password = UserPreference.getUserPassword(this, userName);
        mUserName.setText(userName);
        mPassword.setText(password);

        if (userName!= null && !mode.isEmpty() && !token.isEmpty()) {
            mUserName.setText(userName);
            if (mode!= null) {
                autoLogin();

            }
        }
    }

    public void login(View view) {


        Boolean test = false;
        if (test){
            for (int j = 1; j <= 40; ++j) {

                addAccount(j);
            }
//            i = i + 1;
            return;
        }


        UserPreference.setUserMode(this, "");
        UserPreference.setUserName(this, "");

        String userName = mUserName.getText().toString();
        String password = mPassword.getText().toString();
        if (userName.isEmpty() || password.isEmpty()) {
            Alert.showAlert(LoginActivity.this, "Đăng nhập không thành công");
            return;
        }
        if (streamCheckBox.isChecked() || viewerCheckBox.isChecked()) {

        } else {
            Alert.showAlert(LoginActivity.this, "Vui lòng chọn chế độ người dùng.");
            return;
        }

        ProgressDialog progressDialog = ProgressDialog.show(this,"Đăng nhập","Vui lòng đợi...");
        /*
        db.collection("users")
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
                           String pwd = snapshot.getString("password");
                           if (pwd!= null && !pwd.isEmpty() && password.equalsIgnoreCase(pwd)) {
                                loginSuccess(userName);
                            } else  {
                               Alert.showAlert(LoginActivity.this, "Đăng nhập không thành công");

                           }

                        } else {
//                            Log.d(TAG, "Current data: null");
                            Alert.showAlert(LoginActivity.this, "Tài khoản không tồn tại");

                        }
                    }
                });

        ArrayList<String> streammerList = new ArrayList<>();
        streammerList.add("account1@streamer.com");
        streammerList.add("account2@streamer.com");
        streammerList.add("account3@streamer.com");
        streammerList.add("account4@streamer.com");
        streammerList.add("account5@streamer.com");
        streammerList.add("account6@streamer.com");
        streammerList.add("account7@streamer.com");
        streammerList.add("account8@streamer.com");
        streammerList.add("account9@streamer.com");
        streammerList.add("account10@streamer.com");


        ArrayList<String> viewerList = new ArrayList<>();
        viewerList.add("account1@viewer.com");
        viewerList.add("account2@viewer.com");
        viewerList.add("account3@viewer.com");
        viewerList.add("account4@viewer.com");
        viewerList.add("account5@viewer.com");
        viewerList.add("account6@viewer.com");
        viewerList.add("account7@viewer.com");
        viewerList.add("account8@viewer.com");
        viewerList.add("account9@viewer.com");
        viewerList.add("account10@viewer.com");

*/
        if (streamCheckBox.isChecked()) {
            userName = userName + "@streamer.com";
        } else if (viewerCheckBox.isChecked()){
            userName = userName + "@viewer.com";
        }


        Call<LoginEntity> call = RetrofitClient.getInstance().getApi()
                .login(new LoginRequest(userName, password));
        String finalUserName = userName;
        call.enqueue(new Callback<LoginEntity>() {
            @Override
            public void onResponse(Call<LoginEntity> call, Response<LoginEntity> response) {
//                UserPreference.setUserName(LoginActivity.this, userName);
//                Intent i = new Intent(LoginActivity.this, USBCameraActivity.class);
//                startActivity(i);
//                LoginActivity.this.finish();
                progressDialog.hide();
                LoginEntity entity = response.body();
                if (entity != null) {
                    loginSuccess(entity);
                } else {
                    Alert.showAlert(LoginActivity.this, "Đăng nhập không thành công");
//                offlineLogin(finalUserName,password);

                }
//                offlineLogin(finalUserName,password);
            }

            @Override
            public void onFailure(Call<LoginEntity> call, Throwable t) {
                progressDialog.hide();
                offlineLogin(finalUserName,password);
//                Alert.showAlert(LoginActivity.this, "Đăng nhập không thành công");
            }
        });

    }
    private void autoLogin() {
        String userName = mUserName.getText().toString();
        String password = mPassword.getText().toString();
        if (userName.isEmpty() || password.isEmpty()) {
            return;
        }
        if (streamCheckBox.isChecked()) {
            userName = userName + "@streamer.com";
        } else if (viewerCheckBox.isChecked()){
            userName = userName + "@viewer.com";
        }
        Call<LoginEntity> call = RetrofitClient.getInstance().getApi()
                .login(new LoginRequest(userName, password));
        String finalUserName = userName;
        call.enqueue(new Callback<LoginEntity>() {
            @Override
            public void onResponse(Call<LoginEntity> call, Response<LoginEntity> response) {

                LoginEntity entity = response.body();
                if (entity != null) {
                    loginSuccess(entity);
                } else {
                    Alert.showAlert(LoginActivity.this, "Đăng nhập không thành công");

                }
            }

            @Override
            public void onFailure(Call<LoginEntity> call, Throwable t) {
                Alert.showAlert(LoginActivity.this, "Đăng nhập không thành công");
            }
        });
    }

    private void offlineLogin(String userName, String password) {
        String account = userName.replace("@streamer.com","").replace("@viewer.com","");
        db.collection("users")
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
                            String pwd = snapshot.getString("password");
                            if (pwd!= null && !pwd.isEmpty() && password.equalsIgnoreCase(pwd)) {
//                                loginSuccess(userName);
                                loginSuccessOffline(userName);
                            } else  {
                                Alert.showAlert(LoginActivity.this, "Đăng nhập không thành công");

                            }

                        } else {
//                            Log.d(TAG, "Current data: null");
                            Alert.showAlert(LoginActivity.this, "Tài khoản không tồn tại");

                        }
                    }
                });
    }

    private  void checkDeviceId(String userName) {
        db = FirebaseFirestore.getInstance();
        db.clearPersistence();


       listenerRegistration = db.collection("users")
                .document(userName)
                .addSnapshotListener(new EventListener<DocumentSnapshot>() {
                    @Override
                    public void onEvent(@Nullable DocumentSnapshot snapshot,
                                        @Nullable FirebaseFirestoreException e) {
                        if(snapshot.getMetadata().isFromCache()) {
                            String password = mPassword.getText().toString();
                            UserPreference.setUserName(LoginActivity.this, userName);
                            UserPreference.setUserPassword(LoginActivity.this, userName, password);
                            UserPreference.setUserMode(LoginActivity.this, "stream");

                            addAccountStreamer(userName,password);
                            return;
                        }
                        if (listenerRegistration != null) {
                            listenerRegistration.remove();
                        }
                        if (e != null) {
                            Log.w(TAG, "Listen failed.", e);
                            return;
                        }

                        if (snapshot != null && snapshot.exists()) {
                            Log.d(TAG, "Current data: " + snapshot.getData());
                            String deviceId = snapshot.getString("deviceId");
                            String appId = snapshot.getString("appID");

                            if (deviceId == null || deviceId.isEmpty() || (deviceInstallId != null && deviceInstallId.equalsIgnoreCase(deviceId)) ) {
                                UserPreference.setUserName(LoginActivity.this, userName);
                                UserPreference.setUserMode(LoginActivity.this, "stream");
                                UserPreference.setUserDeviceId(LoginActivity.this, deviceInstallId);
                                String password = mPassword.getText().toString();
                                UserPreference.setUserPassword(LoginActivity.this, userName, password);


//                                if(appId != null) {
//                                    UserPreference.setUserAppId(LoginActivity.this, appId);
//                                }


                                Intent i = new Intent(LoginActivity.this, StreamActivity.class);
                                i.putExtra("account",userName);
//                                i.putExtra("appId",appId);

                                startActivity(i);
                                LoginActivity.this.finish();
                            } else {
                                Alert.showAlert(LoginActivity.this, "Tài khoản đã đăng nhập ở thiết bị khác!");

                            }

                        } else {
                            Log.d(TAG, "Current data: null");
//                            Alert.showAlert(LoginActivity.this, "Không thể kết nối");
                            String password = mPassword.getText().toString();
                            UserPreference.setUserName(LoginActivity.this, userName);
                            UserPreference.setUserPassword(LoginActivity.this, userName, password);
                            UserPreference.setUserMode(LoginActivity.this, "stream");

                            addAccountStreamer(userName,password);


                        }
                    }
                });
    }

    private  void checkAppConfig() {
        db = FirebaseFirestore.getInstance();


        listenerConfigRegistration = db.collection("config")
                .document("agora")
                .addSnapshotListener(new EventListener<DocumentSnapshot>() {
                    @Override
                    public void onEvent(@Nullable DocumentSnapshot snapshot,
                                        @Nullable FirebaseFirestoreException e) {
                        if (listenerConfigRegistration != null) {
                            listenerConfigRegistration.remove();
                        }
                        if (e != null) {
                            Log.w(TAG, "Listen failed.", e);
                            return;
                        }

                        if (snapshot != null && snapshot.exists()) {
                            Log.d(TAG, "Current data: " + snapshot.getData());
                            String appCert = snapshot.getString("appCertificate");
                            String appId = snapshot.getString("appID");

                           UserPreference.setAppCertId(LoginActivity.this,appCert);
                           UserPreference.setUserAppId(LoginActivity.this,appId);
                           checkLoggedInUser();

                        }
                    }
                });
    }

    private  void checkViewerDeviceId(String userName, LoginEntity entity) {
        db = FirebaseFirestore.getInstance();

        listenerRegistration = db.collection("users")
                .document(userName)
                .addSnapshotListener(new EventListener<DocumentSnapshot>() {
                    @Override
                    public void onEvent(@Nullable DocumentSnapshot snapshot,
                                        @Nullable FirebaseFirestoreException e) {
                        if (listenerRegistration != null) {
                            listenerRegistration.remove();
                        }
                        if (e != null) {
                            Log.w(TAG, "Listen failed.", e);
                            return;
                        }

                        if (snapshot != null && snapshot.exists()) {
                            Log.d(TAG, "Current data: " + snapshot.getData());
                            String deviceId = snapshot.getString("viewerDeviceId");
                            String appId = snapshot.getString("appID");

//                            if (deviceId == null || deviceId.isEmpty() || (deviceInstallId != null && deviceInstallId.equalsIgnoreCase(deviceId)) ) {
                                UserPreference.setUserMode(LoginActivity.this, "view");
                                UserPreference.setUserName(LoginActivity.this, userName);
                                UserPreference.setUserDeviceId(LoginActivity.this, deviceInstallId);
                                String password = mPassword.getText().toString();
                                UserPreference.setUserPassword(LoginActivity.this, userName, password);
                                Intent i = new Intent(LoginActivity.this, USBCameraActivity.class);
                                i.putExtra("account",userName);
                                i.putExtra("userId",entity.getUser().id);
                                startActivity(i);
                                LoginActivity.this.finish();
//                            } else {
////                                Alert.showAlert(LoginActivity.this, "Tài khoản đã đăng nhập ở thiết bị khác!");
//                                UserPreference.setUserDeviceId(LoginActivity.this, deviceInstallId);
//
//                                ConfirmViewerLoginFragment confirmViewerLoginFragment = new ConfirmViewerLoginFragment();
//                                confirmViewerLoginFragment.callback = new ConfirmViewerLoginFragmentCallBack() {
//                                    @Override
//                                    public void onConfirmViewerLogin(Boolean confirm) {
//                                        if (confirm){
//                                            confirmViewerLogin(userName);
//                                        }
//                                    }
//
//
//                                };
//                                confirmViewerLoginFragment.show(getSupportFragmentManager(), CameraConfirmationDialogFragment.TAG);
//
//                            }

                        } else {
                            Log.d(TAG, "Current data: null");
//                            Alert.showAlert(LoginActivity.this, "Không thể kết nối");
                            String password = mPassword.getText().toString();
                            UserPreference.setUserName(LoginActivity.this, userName);
                            UserPreference.setUserPassword(LoginActivity.this, userName, password);
                            UserPreference.setUserMode(LoginActivity.this, "view");
                            addAccount(userName,password);

                            Intent i = new Intent(LoginActivity.this, USBCameraActivity.class);
                            i.putExtra("account",userName);
                            i.putExtra("userId",entity.getUser().id);

                            startActivity(i);
                            LoginActivity.this.finish();

                        }
                    }
                });
    }

    private void confirmViewerLogin(String userName) {
        db.collection("users").document(userName).update("viewerDeviceChanged",true)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void unused) {

                    }
                });



        UserPreference.setUserMode(LoginActivity.this, "view");
        UserPreference.setUserName(LoginActivity.this, userName);

        Intent i = new Intent(LoginActivity.this, USBCameraActivity.class);
        i.putExtra("account",userName);
        startActivity(i);
        LoginActivity.this.finish();

    }

    private void loginSuccess(LoginEntity loginEntity) {
        if (!loginEntity.user.getStatus().equalsIgnoreCase("Active")){
            Alert.showAlert(LoginActivity.this, "Tài khoản đã hết hạn. Vui lòng liên hệ gia hạn!");

            return;
        }

        UserPreference.setUserToken(this, loginEntity.token);

        String userName = loginEntity.user.email.replace("@streamer.com","").replace("@viewer.com","");

        if (streamCheckBox.isChecked()) {
           checkDeviceId(userName);
        } else  if (viewerCheckBox.isChecked()) {
            checkViewerDeviceId(userName,loginEntity);

//            UserPreference.setUserMode(LoginActivity.this, "view");
//            UserPreference.setUserName(LoginActivity.this, userName);
//            UserPreference.setUserDeviceId(LoginActivity.this, deviceInstallId);
//            String password = mPassword.getText().toString();
//            UserPreference.setUserPassword(LoginActivity.this, userName, password);
//            Intent i = new Intent(LoginActivity.this, USBCameraActivity.class);
//            i.putExtra("account",userName);
//            startActivity(i);
//            LoginActivity.this.finish();


        } else {
            Alert.showAlert(LoginActivity.this, "Đăng nhập không thành công");
        }
    }
    private void loginSuccessOffline(String userName) {
//        UserPreference.setUserToken(this, loginEntity.token);

//        String userName = loginEntity.user.email.replace("@streamer.com","").replace("@viewer.com","");

        if (streamCheckBox.isChecked()) {
            checkDeviceId(userName);
        } else  if (viewerCheckBox.isChecked()) {
            UserPreference.setUserMode(this, "view");
            UserPreference.setUserName(this, userName);

            Intent i = new Intent(LoginActivity.this, USBCameraActivity.class);
            i.putExtra("account",userName);
            startActivity(i);
            LoginActivity.this.finish();
        } else {
            Alert.showAlert(LoginActivity.this, "Đăng nhập không thành công");
        }
    }
    private void addAccount(int i) {
        db = FirebaseFirestore.getInstance();

        Map<String, Object> city = new HashMap<>();
        city.put("appID", "e0fd6291f7824f87bad4fafd75c0170c");
        city.put("password", "a123456");
        city.put("appCertificate", "389ccbea852f43039ea9a13e7e9df35c");


        String userName = "tkd"+ i ;
        if (i < 10) {
            userName = "tkd0"+ i;
        }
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

    private void addAccount(String userName, String pwd) {
        if (userName.isEmpty() || pwd.isEmpty()) {
            return;
        }
        db = FirebaseFirestore.getInstance();

        Map<String, Object> city = new HashMap<>();
        city.put("appID", "e0fd6291f7824f87bad4fafd75c0170c");
        city.put("password", pwd);
        city.put("appCertificate", "389ccbea852f43039ea9a13e7e9df35c");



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

    private void addAccountStreamer(String userName, String pwd) {
        if (userName.isEmpty() || pwd.isEmpty()) {
            return;
        }
        db = FirebaseFirestore.getInstance();

        Map<String, Object> city = new HashMap<>();
        city.put("appID", "e0fd6291f7824f87bad4fafd75c0170c");
        city.put("password", pwd);
        city.put("appCertificate", "389ccbea852f43039ea9a13e7e9df35c");



        db.collection("users").document(userName)
                .set(city)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        Log.d(TAG, "DocumentSnapshot successfully written!");
                        Intent i = new Intent(LoginActivity.this, StreamActivity.class);
                        i.putExtra("account",userName);
                        startActivity(i);
                        LoginActivity.this.finish();

                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.w(TAG, "Error writing document", e);
                    }
                });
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
}
