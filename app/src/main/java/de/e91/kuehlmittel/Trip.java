package de.e91.kuehlmittel;

import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.Locale;

/**
 * Records one drive and sums it up afterwards: duration, distance, average and maximum speed, engine
 * speed and coolant temperature, and fuel use (if the car supplies the fuel rate). Values come in from
 * the OBD loop with {@link #sample}; {@link #save} writes the finished trip for the settings screen and
 * the short overlay summary.
 */
final class Trip {
    private long startMs, lastMs;
    private int n;
    private double sumRpm, maxRpm, sumCool, maxCool;
    private double maxSpeed, distanceKm, fuelL;
    private boolean hasFuel, moved;

    Trip() { startMs = lastMs = android.os.SystemClock.elapsedRealtime(); }

    /** True once the car actually moved, so a brief idle at the start is not counted as a trip. */
    boolean moved() { return moved; }

    /** speedKmh / coolC / fuelRateLh may be NaN when the car does not supply them. */
    void sample(double rpm, double speedKmh, double coolC, double fuelRateLh) {
        long now = android.os.SystemClock.elapsedRealtime();
        double dt = (now - lastMs) / 1000.0;   // seconds since the last sample
        lastMs = now;
        n++;
        if (!Double.isNaN(rpm)) { sumRpm += rpm; maxRpm = Math.max(maxRpm, rpm); }
        if (!Double.isNaN(coolC)) { sumCool += coolC; maxCool = Math.max(maxCool, coolC); }
        if (!Double.isNaN(speedKmh) && dt > 0 && dt < 10) {
            distanceKm += speedKmh * dt / 3600.0;
            maxSpeed = Math.max(maxSpeed, speedKmh);
            if (speedKmh > 2) moved = true;
        }
        if (!Double.isNaN(fuelRateLh) && dt > 0 && dt < 10) { fuelL += fuelRateLh * dt / 3600.0; hasFuel = true; }
    }

    private double durationSec() { return (lastMs - startMs) / 1000.0; }

    /** Builds the JSON for the finished trip and stores it. */
    void save(SharedPreferences p) {
        try {
            double dur = durationSec();
            double avgSpeed = dur > 0 ? distanceKm / (dur / 3600.0) : 0;
            JSONObject o = new JSONObject();
            o.put("end", System.currentTimeMillis());
            o.put("durationSec", Math.round(dur));
            o.put("distanceKm", distanceKm);
            o.put("avgSpeed", avgSpeed);
            o.put("maxSpeed", maxSpeed);
            o.put("avgRpm", n > 0 ? sumRpm / n : 0);
            o.put("maxRpm", maxRpm);
            o.put("avgCool", n > 0 ? sumCool / n : 0);
            o.put("maxCool", maxCool);
            o.put("fuelL", hasFuel ? fuelL : -1);
            o.put("per100", hasFuel && distanceKm > 0.3 ? fuelL / distanceKm * 100.0 : -1);
            p.edit().putString(Prefs.LAST_TRIP, o.toString()).apply();
        } catch (Exception ignored) { }
    }

    // ---------- reading a stored trip for display ----------

    /** Lines for the settings screen, or null if there is no stored trip. */
    static java.util.List<String[]> lines(SharedPreferences p) {
        String s = p.getString(Prefs.LAST_TRIP, "");
        if (s.isEmpty()) return null;
        try {
            JSONObject o = new JSONObject(s);
            java.util.List<String[]> l = new java.util.ArrayList<>();
            long dur = o.optLong("durationSec");
            l.add(new String[]{T.t("Duration", "Dauer"), dur / 60 + " min " + dur % 60 + " s"});
            double dist = o.optDouble("distanceKm");
            if (dist >= 0.1) l.add(new String[]{T.t("Distance", "Strecke"), dec(dist, 1) + " km"});
            l.add(new String[]{T.t("Avg / max speed", "⌀ / max Tempo"),
                    Math.round(o.optDouble("avgSpeed")) + " / " + Math.round(o.optDouble("maxSpeed")) + " km/h"});
            l.add(new String[]{T.t("Avg / max rpm", "⌀ / max Drehzahl"),
                    Math.round(o.optDouble("avgRpm")) + " / " + Math.round(o.optDouble("maxRpm")) + T.t(" rpm", " U/min")});
            l.add(new String[]{T.t("Avg / max coolant", "⌀ / max Kühlmittel"),
                    T.temp((int) Math.round(o.optDouble("avgCool"))) + " / " + T.temp((int) Math.round(o.optDouble("maxCool")))});
            double per100 = o.optDouble("per100", -1), fuel = o.optDouble("fuelL", -1);
            if (per100 >= 0) l.add(new String[]{T.t("Consumption", "Verbrauch"), dec(per100, 1) + T.t(" l/100km", " l/100km")});
            if (fuel >= 0) l.add(new String[]{T.t("Fuel used", "Verbraucht"), dec(fuel, 2) + " l"});
            return l;
        } catch (Exception e) { return null; }
    }

    /** Compact multi-line text for the brief overlay summary when the engine goes off. */
    static String overlayText(SharedPreferences p) {
        java.util.List<String[]> l = lines(p);
        if (l == null) return null;
        StringBuilder b = new StringBuilder();
        for (String[] row : l) b.append(row[0]).append("\n").append(row[1]).append("\n");
        return b.toString().trim();
    }

    private static String dec(double v, int d) {
        String s = String.format(Locale.US, d == 1 ? "%.1f" : "%.2f", v);
        return T.de ? s.replace('.', ',') : s;
    }
}
