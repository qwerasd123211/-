package com.thermoguard.app.data.remote.model;

import java.util.List;

public class WeatherNowResponse {
    public String code;
    public NowBean now;

    public static class NowBean {
        public String temp;
        public String feelsLike;
        public String text;
        public String windDir;
        public String windScale;
        public String humidity;
    }

    public static class CityResponse {
        public String code;
        public List<LocationBean> location;
    }

    public static class LocationBean {
        public String id;
        public String name;
    }
}
