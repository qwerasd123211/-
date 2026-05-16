package com.thermoguard.app.data.remote;

import java.util.LinkedHashMap;
import java.util.Map;

public final class CityPresets {
    private CityPresets() {}

    public static class City {
        public final String name;
        public final double lat;
        public final double lon;

        public City(String name, double lat, double lon) {
            this.name = name; this.lat = lat; this.lon = lon;
        }
    }

    public static final Map<String, City> CITIES = new LinkedHashMap<>();
    static {
        put("北京", 39.9042, 116.4074);
        put("上海", 31.2304, 121.4737);
        put("广州", 23.1291, 113.2644);
        put("深圳", 22.5431, 114.0579);
        put("杭州", 30.2741, 120.1551);
        put("成都", 30.5728, 104.0668);
        put("武汉", 30.5928, 114.3055);
        put("南京", 32.0603, 118.7969);
        put("西安", 34.3416, 108.9398);
        put("重庆", 29.4316, 106.9123);
        put("天津", 39.0842, 117.2009);
        put("苏州", 31.2990, 120.5853);
        put("长沙", 28.2282, 112.9388);
        put("郑州", 34.7466, 113.6253);
        put("济南", 36.6512, 116.9972);
        put("青岛", 36.0671, 120.3826);
        put("大连", 38.9140, 121.6147);
        put("厦门", 24.4798, 118.0894);
        put("福州", 26.0745, 119.2965);
        put("昆明", 25.0389, 102.7183);
    }

    private static void put(String name, double lat, double lon) {
        CITIES.put(name, new City(name, lat, lon));
    }

    public static City get(String name) {
        return CITIES.get(name);
    }
}
