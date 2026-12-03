package org.pacificlife.core;

import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Build;

import java.util.ArrayList;
import java.util.List;

import org.pacificlife.core.Capability.Availability;

/**
 * Asks the OS what is really there instead of assuming it. Apps built on PacificLifeROM
 * must call this rather than hard-code "we are on an Oculus Go": the same APK may run on
 * a phone or an emulator, and experimental features (hands, 6DoF) depend on the companion.
 * Every result carries its evidence so the UI can show WHY something is reported.
 */
public final class CapabilityProbe {
    private CapabilityProbe() {}

    public static List<Capability> probe(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        List<Capability> out = new ArrayList<>();

        out.add(new Capability("device.identity", Availability.UNKNOWN,
                Build.MANUFACTURER + " / " + Build.MODEL + " / " + Build.DEVICE
                        + " / api " + Build.VERSION.SDK_INT));
        // Informational only: we never rely on the model string to enable features.
        out.add(feature(pm, "android.software.vr.mode", "vr.mode"));
        out.add(feature(pm, "android.hardware.vr.high_performance", "vr.high_performance"));
        out.add(feature(pm, "android.software.freeform_window_management", "windowing.freeform"));
        out.add(feature(pm, "android.software.picture_in_picture", "windowing.pip"));
        out.add(feature(pm, "android.hardware.sensor.gyroscope", "sensor.gyroscope"));
        out.add(feature(pm, "android.hardware.camera", "camera"));
        out.add(feature(pm, "android.hardware.wifi", "wifi"));
        out.add(feature(pm, "android.hardware.bluetooth", "bluetooth"));

        SensorManager sm = (SensorManager) ctx.getSystemService(Context.SENSOR_SERVICE);
        boolean rotation = sm != null && sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null;
        out.add(new Capability("sensor.rotation_vector",
                rotation ? Availability.AVAILABLE : Availability.UNAVAILABLE,
                "SensorManager.getDefaultSensor(TYPE_ROTATION_VECTOR)"));

        // Package names documented by the upstream OpenPacific README.
        out.add(pkg(pm, "com.oculus.horizon", "oculus.horizon"));
        out.add(pkg(pm, "com.oculus.ocms", "oculus.ocms_library"));
        return out;
    }

    private static Capability feature(PackageManager pm, String name, String id) {
        boolean has = pm.hasSystemFeature(name);
        return new Capability(id, has ? Availability.AVAILABLE : Availability.UNAVAILABLE,
                "hasSystemFeature(" + name + ")");
    }

    private static Capability pkg(PackageManager pm, String name, String id) {
        try {
            pm.getPackageInfo(name, 0);
            return new Capability(id, Availability.AVAILABLE, "package installed: " + name);
        } catch (PackageManager.NameNotFoundException e) {
            return new Capability(id, Availability.UNAVAILABLE, "package not installed: " + name);
        }
    }
}
