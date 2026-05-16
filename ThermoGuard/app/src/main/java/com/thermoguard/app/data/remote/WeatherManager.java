package com.thermoguard.app.data.remote;

import android.util.Log;

import com.google.gson.annotations.SerializedName;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;
import javax.inject.Singleton;

import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Query;

@Singleton
public class WeatherManager {
    private static final String TAG = "WeatherManager";

    // Free, no API key needed
    private static final String WEATHER_BASE = "https://api.open-meteo.com/";
    private static final String GEO_BASE = "https://geocoding-api.open-meteo.com/";

    private final WeatherApi weatherApi;
    private final GeoApi geoApi;

    interface WeatherApi {
        @GET("/v1/forecast")
        Call<WeatherResponse> getWeather(
                @Query("latitude") double lat,
                @Query("longitude") double lon,
                @Query("current_weather") boolean cw
        );
    }

    interface GeoApi {
        @GET("/v1/search")
        Call<GeoResponse> searchCity(
                @Query("name") String name,
                @Query("count") int count,
                @Query("language") String lang
        );
    }

    // --- Response models ---
    static class WeatherResponse {
        @SerializedName("current_weather")
        CurrentWeather currentWeather;
    }

    static class CurrentWeather {
        double temperature;
        @SerializedName("windspeed")
        double windSpeed;
        @SerializedName("winddirection")
        double windDirection;
        @SerializedName("weathercode")
        int weatherCode;
    }

    static class GeoResponse {
        List<GeoResult> results;
    }

    static class GeoResult {
        double latitude;
        double longitude;
        String name;
        @SerializedName("country_code")
        String countryCode;
    }

    // --- Public data class ---
    public static class WeatherData {
        public String city;
        public double temperature;
        public String condition;
        public String windDesc;
        public long updateTime;
        public String error;

        WeatherData(String city, double t, String c) {
            this.city = city; this.temperature = t; this.condition = c;
            this.updateTime = System.currentTimeMillis();
        }

        static WeatherData error(String msg) {
            WeatherData d = new WeatherData("", 0, "");
            d.error = msg;
            return d;
        }
    }

    @Inject
    public WeatherManager() {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build();

        weatherApi = new Retrofit.Builder()
                .baseUrl(WEATHER_BASE).client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build().create(WeatherApi.class);

        geoApi = new Retrofit.Builder()
                .baseUrl(GEO_BASE).client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build().create(GeoApi.class);
    }

    /**
     * Fetch weather for any Chinese city name.
     * Try presets first, then geocode via API, then get weather.
     */
    public WeatherData fetchWeather(String cityName) {
        double lat, lon;

        // Step 1: Try preset cities (fast, no API call)
        CityPresets.City preset = CityPresets.get(cityName);
        if (preset != null) {
            lat = preset.lat;
            lon = preset.lon;
        } else {
            // Step 2: Geocode the city name
            Log.d(TAG, "Geocoding: " + cityName);
            try {
                Response<GeoResponse> geoResp =
                        geoApi.searchCity(cityName, 3, "zh").execute();

                if (!geoResp.isSuccessful() || geoResp.body() == null
                        || geoResp.body().results == null
                        || geoResp.body().results.isEmpty()) {
                    Log.e(TAG, "Geocode failed: " + geoResp.code());
                    // Try English as fallback
                    Response<GeoResponse> geoRespEn =
                            geoApi.searchCity(cityName, 3, "en").execute();
                    if (!geoRespEn.isSuccessful() || geoRespEn.body() == null
                            || geoRespEn.body().results == null
                            || geoRespEn.body().results.isEmpty()) {
                        return WeatherData.error("未找到城市「" + cityName + "」");
                    }
                    GeoResult r = geoRespEn.body().results.get(0);
                    lat = r.latitude;
                    lon = r.longitude;
                } else {
                    GeoResult r = geoResp.body().results.get(0);
                    lat = r.latitude;
                    lon = r.longitude;
                }
            } catch (IOException e) {
                Log.e(TAG, "Geocode network error", e);
                return WeatherData.error("网络异常，请检查连接");
            }
        }

        // Step 3: Get weather
        try {
            Response<WeatherResponse> resp =
                    weatherApi.getWeather(lat, lon, true).execute();

            if (resp.isSuccessful() && resp.body() != null
                    && resp.body().currentWeather != null) {
                CurrentWeather cw = resp.body().currentWeather;
                WeatherData d = new WeatherData(cityName, cw.temperature,
                        weatherCodeToText(cw.weatherCode));
                d.windDesc = windDirToText(cw.windDirection) + " " + cw.windSpeed + "km/h";
                Log.d(TAG, cityName + ": " + cw.temperature + "°C " + d.condition);
                return d;
            } else {
                Log.e(TAG, "Weather API failed: " + resp.code());
                return WeatherData.error("天气获取失败 (" + resp.code() + ")");
            }
        } catch (IOException e) {
            Log.e(TAG, "Weather network error", e);
            return WeatherData.error("网络异常");
        }
    }

    private String weatherCodeToText(int code) {
        if (code == 0) return "晴";
        if (code <= 3) return "多云";
        if (code == 45 || code == 48) return "雾";
        if (code <= 55) return "小雨";
        if (code <= 65) return "雨";
        if (code <= 77) return "雪";
        if (code <= 82) return "阵雨";
        if (code <= 99) return "雷暴";
        return "未知";
    }

    private String windDirToText(double deg) {
        if (deg >= 337.5 || deg < 22.5) return "北风";
        if (deg < 67.5) return "东北风";
        if (deg < 112.5) return "东风";
        if (deg < 157.5) return "东南风";
        if (deg < 202.5) return "南风";
        if (deg < 247.5) return "西南风";
        if (deg < 292.5) return "西风";
        return "西北风";
    }
}
