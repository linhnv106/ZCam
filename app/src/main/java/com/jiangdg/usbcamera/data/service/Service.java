package com.jiangdg.usbcamera.data.service;

import com.jiangdg.usbcamera.constant.Config;
import com.jiangdg.usbcamera.data.body.LoginRequest;
import com.jiangdg.usbcamera.data.body.RoomRequest;
import com.jiangdg.usbcamera.data.entity.ChannelEntity;
import com.jiangdg.usbcamera.data.entity.LoginEntity;
import com.jiangdg.usbcamera.data.entity.RoomEntity;
import com.jiangdg.usbcamera.data.entity.StreamEntity;
import com.jiangdg.usbcamera.data.entity.ViewerEntity;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface Service {
    @POST(Config.LOGIN)
    Call<LoginEntity> login(@Body LoginRequest loginRequest) ;

    @POST(Config.CREATE_ROOM)
    Call<RoomEntity> createRoom(@Body RoomRequest roomRequest) ;


    @GET(Config.GET_STREAMLIST)
    Call<List<StreamEntity>> getStreamList() ;

    @POST(Config.GET_CHANNEL)
    Call<ChannelEntity> getChannel(@Query("account") String account, @Body RoomRequest roomRequest) ;

    @POST(Config.CREATE_ROOM_NEW)
    Call<RoomEntity> createRoomNew(@Body RoomRequest roomRequest) ;

    @GET(Config.GET_VIEWER_TOKEN)
    Call<ViewerEntity> getViewerToken(@Path("userid") String userid) ;
}
