package com.jiangdg.usbcamera.view;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.jiangdg.usbcamera.data.body.LoginRequest;
import com.jiangdg.usbcamera.data.body.RoomRequest;
import com.jiangdg.usbcamera.data.entity.LoginEntity;
import com.jiangdg.usbcamera.data.entity.RoomEntity;
import com.jiangdg.usbcamera.data.network.RetrofitClient;
import com.jiangdg.usbcamera.utils.Alert;
import com.mkapp.zcam.R;

import butterknife.BindView;
import butterknife.ButterKnife;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RoomActivity extends AppCompatActivity {
    @BindView(R.id.et_room)
    public EditText mRoomName;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_room);
        ButterKnife.bind(this);
    }

    public void createRoom(View view) {
        createToken(true);

    }

    public void joinRoom(View view) {
        createToken(false);
    }

    private void createToken(boolean isHost) {
        String roomName = mRoomName.getText().toString();
//        RoomRequest roomRequest = new RoomRequest(roomName, isHost ? "1" : "0");
//        Call<RoomEntity> call = RetrofitClient.getInstance().getApi().createRoom(roomRequest);
//        call.enqueue(new Callback<RoomEntity>() {
//            @Override
//            public void onResponse(Call<RoomEntity> call, Response<RoomEntity> response) {
//                RoomEntity res = response.body();
//                String token = res.getToken();
//                if (!TextUtils.isEmpty(token)) {
//                    Intent i = new Intent(RoomActivity.this, USBCameraActivity.class);
//                    i.putExtra("channel", res.getChannel());
//                    i.putExtra("token", res.getToken());
//                    i.putExtra("is_host", isHost);
//                    startActivity(i);
//                }
//            }
//
//            @Override
//            public void onFailure(Call<RoomEntity> call, Throwable t) {
//                Alert.showAlert(RoomActivity.this, "Không thể tạo phòng");
//            }
//        });


    }
}
