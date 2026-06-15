package com.thermoguard.app.util;

public final class EnergyCalculator {
    private EnergyCalculator() {}

    private static final double CARBON_FACTOR_KG_PER_KWH = 0.5;

    public static double calculateKwh(double powerWatts, double durationMinutes) {
        return powerWatts * (durationMinutes / 60.0) / 1000.0;
    }

    public static double calculateCarbonKg(double consumptionKwh) {
        return consumptionKwh * CARBON_FACTOR_KG_PER_KWH;
    }

    public static double estimateCost(double consumptionKwh, double pricePerKwh) {
        return consumptionKwh * pricePerKwh;
    }
}
