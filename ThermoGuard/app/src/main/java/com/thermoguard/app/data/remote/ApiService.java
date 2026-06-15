package com.thermoguard.app.data.remote;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    @GET("/api/sensors")
    Call<Map<String, Object>> getSensors();

    @GET("/api/sensors/{id}")
    Call<Map<String, Object>> getSensor(@Path("id") String id);

    @POST("/api/sensors")
    Call<Map<String, Object>> registerSensor(@Body Map<String, Object> body);

    @PUT("/api/sensors/{id}")
    Call<Map<String, Object>> updateSensor(@Path("id") String id, @Body Map<String, Object> body);

    @GET("/api/temperature/history")
    Call<Map<String, Object>> getTemperatureHistory(
            @Query("sensor_id") String sensorId,
            @Query("from") long from,
            @Query("to") long to
    );

    @GET("/api/temperature/latest")
    Call<Map<String, Object>> getLatestTemperatures();

    @POST("/api/temperature/upload")
    Call<Map<String, Object>> uploadTemperature(@Body Map<String, Object> body);

    @POST("/api/temperature/batch")
    Call<Map<String, Object>> batchUploadTemperature(@Body Map<String, Object> body);

    @GET("/api/alerts")
    Call<Map<String, Object>> getAlerts(
            @Query("handled") boolean handled,
            @Query("from") long from,
            @Query("to") long to
    );

    @PUT("/api/alerts/{id}/handle")
    Call<Map<String, Object>> handleAlert(@Path("id") String id);

    @PUT("/api/alerts/handle-all")
    Call<Map<String, Object>> handleAllAlerts();

    @GET("/api/statistics")
    Call<Map<String, Object>> getStatistics(
            @Query("sensor_id") String sensorId,
            @Query("from") long from,
            @Query("to") long to
    );

    @GET("/api/statistics/overview")
    Call<Map<String, Object>> getStatisticsOverview();

    @GET("/api/scenarios")
    Call<Map<String, Object>> getScenarios();

    @PUT("/api/scenarios/{id}")
    Call<Map<String, Object>> updateScenario(@Path("id") String id, @Body Map<String, Object> body);

    @GET("/api/weather")
    Call<Map<String, Object>> getWeather(@Query("city") String city);

    @POST("/api/ai/chat")
    Call<Map<String, Object>> chatWithAI(@Body Map<String, Object> body);

    @POST("/api/auth/login")
    Call<Map<String, Object>> login(@Body Map<String, Object> body);

    @POST("/api/auth/register")
    Call<Map<String, Object>> register(@Body Map<String, Object> body);

    @GET("/api/auth/me")
    Call<Map<String, Object>> getCurrentUser();

    @PUT("/api/auth/password")
    Call<Map<String, Object>> changePassword(@Body Map<String, Object> body);
}
