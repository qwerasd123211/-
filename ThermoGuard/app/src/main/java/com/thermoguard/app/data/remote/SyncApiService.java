package com.thermoguard.app.data.remote;

import com.google.gson.JsonObject;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface SyncApiService {

    @GET("/api/sensors")
    Call<List<Map<String, Object>>> getSensors();

    @PUT("/api/sensors/{id}/threshold")
    Call<JsonObject> updateThreshold(@Path("id") long id, @Body Map<String, Double> body);

    @POST("/api/temperature/batch")
    Call<JsonObject> uploadBatch(@Body Map<String, Object> body);

    @GET("/api/temperature/history")
    Call<List<Map<String, Object>>> getHistory(
            @Query("sensor_id") long sensorId,
            @Query("from") long from,
            @Query("to") long to,
            @Query("limit") int limit);

    @POST("/api/alerts/upload")
    Call<JsonObject> uploadAlert(@Body Map<String, Object> alert);
}
