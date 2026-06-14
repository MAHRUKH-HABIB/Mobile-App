package com.project.project_help;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.telephony.SmsManager;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import java.util.HashSet;
import java.util.Set;

public class LiveLocationService extends Service {

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private Handler handler;
    private Runnable stopRunnable;
    SharedPreferences sharedPreferences;
    private boolean isFirstCallDone = false;
    private int totalMessagesSent = 0; // Kitne SMS bheje gaye count karne ke liye

    @Override
    public void onCreate() {
        super.onCreate();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        sharedPreferences = getSharedPreferences("EmergencyContacts", MODE_PRIVATE);
        handler = new Handler(Looper.getMainLooper());
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(1, createNotification());

        // Service start hote hi status bhejo
        sendStatusUpdate("Live location service started", true);

        startLocationUpdates();

        // 5 minute baad auto stop
        stopRunnable = () -> stopSelf();
        handler.postDelayed(stopRunnable, 5 * 60 * 1000); // 5 min

        return START_STICKY;
    }

    private void startLocationUpdates() {
        LocationRequest locationRequest = LocationRequest.create();
        locationRequest.setInterval(30000); // 30 seconds
        locationRequest.setFastestInterval(30000);
        locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null) return;
                for (Location location : locationResult.getLocations()) {
                    sendLocationToAllContacts(location);
                    if (!isFirstCallDone) {
                        makeCallToFirstContact();
                        isFirstCallDone = true;
                    }
                }
            }
        };

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
        {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
        } else {
            sendStatusUpdate("Error: Location permission not granted", false);
        }
    }

    private void sendLocationToAllContacts(Location location) {
        Set<String> contacts = sharedPreferences.getStringSet("contacts", new HashSet<>());

        if (contacts.isEmpty()) {
            sendStatusUpdate("Error: No emergency contacts found", false);
            return;
        }

        String customMsg = sharedPreferences.getString("custom_message", "EMERGENCY! I need help.");
        String mapsLink = "https://maps.google.com/?q=" + location.getLatitude() + "," + location.getLongitude();
        String message = customMsg + "\nLive Location: " + mapsLink;

        SmsManager smsManager = SmsManager.getDefault();
        int successCount = 0;
        for (String contact : contacts) {
            String[] parts = contact.split("\\|");
            if (parts.length > 1) {
                String number = parts[1];
                try {
                    smsManager.sendTextMessage(number, null, message, null, null);
                    successCount++;
                    totalMessagesSent++;
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }

        // Status update bhejo activity ko
        sendStatusUpdate("✓ Live location sent to " + successCount + " contacts. Total: " + totalMessagesSent, true);
    }

    private void makeCallToFirstContact() {
        Set<String> contacts = sharedPreferences.getStringSet("contacts", new HashSet<>());
        if (!contacts.isEmpty()) {
            String firstContact = contacts.iterator().next().split("\\|")[1];
            Intent callIntent = new Intent(Intent.ACTION_CALL);
            callIntent.setData(Uri.parse("tel:" + firstContact));
            callIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                startActivity(callIntent);
                sendStatusUpdate("Calling emergency contact: " + firstContact, true);
            } else {
                sendStatusUpdate("Error: Call permission not granted", false);
            }
        }
    }

    // Activity ko status bhejne ke liye ye method add kiya
    private void sendStatusUpdate(String message, boolean isSuccess) {
        Intent intent = new Intent("EMERGENCY_STATUS_UPDATE");
        intent.putExtra("message", message);
        intent.putExtra("isSuccess", isSuccess);
        sendBroadcast(intent);
    }

    private Notification createNotification() {
        return new NotificationCompat.Builder(this, "LiveLocationChannel")
                .setContentTitle("Emergency Help Active")
                .setContentText("Sharing live location to emergency contacts")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "LiveLocationChannel",
                    "Live Location Service",
                    NotificationManager.IMPORTANCE_HIGH
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (fusedLocationClient!= null && locationCallback!= null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
        if (handler!= null && stopRunnable!= null) {
            handler.removeCallbacks(stopRunnable);
        }
        sendStatusUpdate("Live location sharing stopped", false);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}