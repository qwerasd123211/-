package com.thermoguard.app.data.remote;

import com.thermoguard.app.data.remote.model.WeatherNowResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface WeatherApiService {
    @GET("/v7/weather/now")
    Call<WeatherNowResponse> getCurrentWeather(
            @Query("location") String locationId,
            @Query("key") String apiKey
    );
}

interface GeoApiService {
    @GET("/v2/city/lookup")
    Call<WeatherNowResponse.CityResponse> lookupCity(
            @Query("location") String cityName,
            @Query("key") String apiKey
    );
}
