package com.taximeter.app;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Looper;

import java.util.Locale;

/** Reads GPS once a second while the meter is running, even with the screen off, and adds each reading to the trip. */
public class TrackService extends Service implements LocationListener {
    private static final String CHANNEL = "meter";
    static volatile boolean running = false;
    static volatile long lastFix = 0;
    static volatile boolean providerOff = false;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            stopSelf();
            return START_NOT_STICKY;
        }
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Meter running", NotificationManager.IMPORTANCE_LOW));
        }
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Meter running")
                .setContentText("Counting distance and time. Open the meter to stop.")
                .setContentIntent(open)
                .setOngoing(true)
                .build();
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        if (!running) {
            try {
                ((LocationManager) getSystemService(LOCATION_SERVICE))
                        .requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, Looper.getMainLooper());
                running = true;
                lastFix = 0;
            } catch (SecurityException | IllegalArgumentException e) {
                stopSelf();
            }
        }
        return START_NOT_STICKY;
    }

    @Override public void onLocationChanged(Location loc) {
        lastFix = System.currentTimeMillis();
        providerOff = false;
        // same clock as the screen's button presses, so events stay in order
        String json = String.format(Locale.US, "{\"k\":\"g\",\"t\":%d,\"s\":%.2f,\"a\":%.1f,\"la\":%.6f,\"lo\":%.6f}",
                lastFix, loc.hasSpeed() ? loc.getSpeed() : -1f, loc.hasAccuracy() ? loc.getAccuracy() : 0f,
                loc.getLatitude(), loc.getLongitude());
        TripLog.get(this).add(json);
    }

    // Older Android versions call these, so they must exist.
    @Override public void onStatusChanged(String provider, int status, Bundle extras) { }
    @Override public void onProviderEnabled(String provider) { providerOff = false; }
    @Override public void onProviderDisabled(String provider) { providerOff = true; }

    @Override public void onDestroy() {
        if (running) ((LocationManager) getSystemService(LOCATION_SERVICE)).removeUpdates(this);
        running = false;
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}
