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

    @GET("/api/v1/sensors")
    Call<Map<String, Object>> getSensors();

    @GET("/api/v1/sensors/{id}")
    Call<Map<String, Object>> getSensor(@Path("id") String id);

    @POST("/api/v1/sensors")
    Call<Map<String, Object>> registerSensor(@Body Map<String, Object> body);

    @PUT("/api/v1/sensors/{id}")
    Call<Map<String, Object>> updateSensor(@Path("id") String id, @Body Map<String, Object> body);

    @GET("/api/v1/temperature/history")
    Call<Map<String, Object>> getTemperatureHistory(
            @Query("sensor_id") String sensorId,
            @Query("from") long from,
            @Query("to") long to
    );

    @GET("/api/v1/temperature/latest")
    Call<Map<String, Object>> getLatestTemperatures();

    @POST("/api/v1/control")
    Call<Map<String, Object>> sendControlCommand(@Body Map<String, Object> command);

    @GET("/api/v1/alerts")
    Call<Map<String, Object>> getAlerts(
            @Query("handled") boolean handled,
            @Query("from") long from,
            @Query("to") long to
    );

    @PUT("/api/v1/alerts/{id}/handle")
    Call<Map<String, Object>> handleAlert(@Path("id") String id);

    @GET("/api/v1/energy/summary")
    Call<Map<String, Object>> getEnergySummary(
            @Query("from") String from,
            @Query("to") String to
    );

    @GET("/api/v1/weather/forecast")
    Call<Map<String, Object>> getWeatherForecast();
}
