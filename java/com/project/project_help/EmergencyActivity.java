package com.project.project_help;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import android.telephony.SmsManager;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import java.util.HashSet;
import java.util.Set;

public class EmergencyActivity extends AppCompatActivity {

    private Button btnEmergency, btnManageContacts, btnStopLive, btnSendMessage;
    private TextView tvStatus;
    private EditText etEmergencyNumber;
    private View rootLayout;
    private static final int PERMISSION_REQUEST_CODE = 100;
    SharedPreferences sharedPreferences;
    private FusedLocationProviderClient fusedLocationClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_emergency);

        rootLayout = findViewById(android.R.id.content);
        btnEmergency = findViewById(R.id.btnEmergency);
        btnManageContacts = findViewById(R.id.btnManageContacts);
        btnStopLive = findViewById(R.id.btnStopLive);
        btnSendMessage = findViewById(R.id.btnSendMessage);
        tvStatus = findViewById(R.id.tvStatus);
        etEmergencyNumber = findViewById(R.id.etEmergencyNumber);
        sharedPreferences = getSharedPreferences("EmergencyContacts", MODE_PRIVATE);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        btnEmergency.setOnClickListener(v -> {
            if (checkPermissions()) {
                doFullEmergency();
            } else {
                requestPermissions();
            }
        });

        btnSendMessage.setOnClickListener(v -> {
            if (checkPermissions()) {
                sendEmergencySMSWithLocation();
            } else {
                requestPermissions();
            }
        });

        btnStopLive.setOnClickListener(v -> stopLiveEmergency());

        btnManageContacts.setOnClickListener(v -> {
            startActivity(new Intent(EmergencyActivity.this, ContactListActivity.class));
        });

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            registerReceiver(new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    String message = intent.getStringExtra("message");
                    boolean isSuccess = intent.getBooleanExtra("isSuccess", true);
                    showSnackbar(message, isSuccess);
                }
            }, new IntentFilter("EMERGENCY_STATUS_UPDATE"), Context.RECEIVER_NOT_EXPORTED);
        }
    }

    private void doFullEmergency() {
        Set<String> contacts = sharedPreferences.getStringSet("contacts", new HashSet<>());
        if (contacts.isEmpty()) {
            showSnackbar("Error: Add emergency contacts first", false);
            return;
        }

        Intent serviceIntent = new Intent(this, LiveLocationService.class);
        ContextCompat.startForegroundService(this, serviceIntent);
        getCurrentLocationAndSend(true);

        showSnackbar("Emergency activated! Sending help alerts", true);
        btnStopLive.setVisibility(View.VISIBLE);
        btnEmergency.setEnabled(false);
    }

    private void sendEmergencySMSWithLocation() {
        Set<String> contacts = sharedPreferences.getStringSet("contacts", new HashSet<>());
        if (contacts.isEmpty()) {
            showSnackbar("Error: Add emergency contacts first", false);
            return;
        }
        getCurrentLocationAndSend(false);
    }

    private void getCurrentLocationAndSend(boolean makeCall) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)!= PackageManager.PERMISSION_GRANTED) {
            showSnackbar("Location permission not granted", false);
            return;
        }

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    String locationText;
                    if (location!= null) {
                        locationText = "https://maps.google.com/?q=" + location.getLatitude() + "," + location.getLongitude();
                    } else {
                        locationText = "Location not found. Turn on GPS";
                        showSnackbar(locationText, false);
                    }

                    String message = etEmergencyNumber.getText().toString();
                    if (message.isEmpty()) {
                        message = "EMERGENCY! I need help. My location: " + locationText;
                    } else {
                        message = message + "\nLocation: " + locationText;
                    }

                    sendSMS(message);

                    if (makeCall) {
                        makeEmergencyCall();
                    }
                })
                .addOnFailureListener(e -> {
                    showSnackbar("Failed to get location: " + e.getMessage(), false);
                });
    }

    private void sendSMS(String message) {
        Set<String> contacts = sharedPreferences.getStringSet("contacts", new HashSet<>());
        if (contacts.isEmpty()) {
            showSnackbar("Error: Add emergency contacts first", false);
            return;
        }

        SmsManager smsManager = SmsManager.getDefault();
        int count = 0;
        for (String contact : contacts) {
            String[] parts = contact.split("\\|");
            if (parts.length > 1) {
                String number = formatNumber(parts[1]); // Fix number format
                try {
                    smsManager.sendTextMessage(number, null, message, null, null);
                    count++;
                } catch (Exception e) {
                    e.printStackTrace();
                    showSnackbar("SMS failed: " + e.getMessage(), false);
                }
            }
        }
        showSnackbar("Message sent to " + count + " contacts", count > 0);
    }

    private String formatNumber(String number) {
        number = number.replaceAll("[^0-9+]", ""); // Remove spaces, dashes
        if (number.startsWith("0")) {
            number = "+92" + number.substring(1); // Convert 0300 to +92300
        } else if (!number.startsWith("+")) {
            number = "+92" + number; // Add +92 if missing
        }
        return number;
    }

    private void makeEmergencyCall() {
        Set<String> contacts = sharedPreferences.getStringSet("contacts", new HashSet<>());
        if (contacts.isEmpty()) return;

        String firstContact = contacts.iterator().next();
        String[] parts = firstContact.split("\\|");
        if (parts.length > 1) {
            String number = formatNumber(parts[1]);
            Intent callIntent = new Intent(Intent.ACTION_CALL);
            callIntent.setData(Uri.parse("tel:" + number));

            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                startActivity(callIntent);
                showSnackbar("Calling " + parts[0], true);
            } else {
                showSnackbar("Call permission not granted", false);
            }
        }
    }

    private void stopLiveEmergency() {
        stopService(new Intent(this, LiveLocationService.class));
        showSnackbar("Live location sharing stopped", true);
        btnStopLive.setVisibility(View.GONE);
        btnEmergency.setEnabled(true);
    }

    private void showSnackbar(String message, boolean isSuccess) {
        Snackbar snackbar = Snackbar.make(rootLayout, message, Snackbar.LENGTH_LONG);
        View snackbarView = snackbar.getView();
        snackbarView.setBackgroundTintList(ContextCompat.getColorStateList(this,
                isSuccess? android.R.color.holo_green_dark : android.R.color.holo_red_dark));

        TextView textView = snackbarView.findViewById(com.google.android.material.R.id.snackbar_text);
        textView.setTextColor(ContextCompat.getColor(this, android.R.color.white));
        textView.setMaxLines(3);

        snackbar.show();
        tvStatus.setText(message);
    }

    private boolean checkPermissions() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestPermissions() {
        showSnackbar("Permissions required for emergency features", false);
        ActivityCompat.requestPermissions(this, new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION,
                Manifest.permission.SEND_SMS,
                Manifest.permission.CALL_PHONE
        }, PERMISSION_REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (checkPermissions()) {
                showSnackbar("Permissions granted", true);
            } else {
                showSnackbar("Permissions denied", false);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopLiveEmergency();
    }
}