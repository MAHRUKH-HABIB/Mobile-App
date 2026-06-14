package com.project.project_help;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    EditText etPin;
    Button btnLogin, btnResetPin;
    TextView tvSetPin;
    SharedPreferences sharedPreferences;
    boolean isPinSet = false;
    String savedPin = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize all views
        etPin = findViewById(R.id.etPin);
        btnLogin = findViewById(R.id.btnLogin);
        btnResetPin = findViewById(R.id.btnResetPin);
        tvSetPin = findViewById(R.id.tvSetPin);

        sharedPreferences = getSharedPreferences("AppData", MODE_PRIVATE);
        savedPin = sharedPreferences.getString("pin", "");
        isPinSet = !savedPin.isEmpty();

        if (!isPinSet) {
            tvSetPin.setText("Set your 4-digit PIN");
            btnLogin.setText("SET PIN");
            btnResetPin.setVisibility(View.GONE);
        } else {
            tvSetPin.setText("Enter your PIN");
            btnLogin.setText("LOGIN");
            btnResetPin.setVisibility(View.VISIBLE);
        }

        btnLogin.setOnClickListener(v -> {
            String enteredPin = etPin.getText().toString().trim();
            if (enteredPin.length() != 4) {
                Toast.makeText(this, "PIN must be 4 digits", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!isPinSet) {
                // Set new PIN
                sharedPreferences.edit().putString("pin", enteredPin).apply();
                Toast.makeText(this, "PIN Set Successfully", Toast.LENGTH_SHORT).show();
                goToMain();
            } else {
                // Check PIN
                if (enteredPin.equals(savedPin)) {
                    goToMain();
                } else {
                    Toast.makeText(this, "Wrong PIN", Toast.LENGTH_SHORT).show();
                    etPin.setText("");
                }
            }
        });

        btnResetPin.setOnClickListener(v -> showResetPinDialog());
    }

    private void showResetPinDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Reset PIN");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint("Enter old PIN");
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        builder.setView(input);

        builder.setPositiveButton("Verify", (dialog, which) -> {
            String oldPin = input.getText().toString();
            if (oldPin.equals(savedPin)) {
                showSetNewPinDialog();
            } else {
                Toast.makeText(this, "Wrong PIN", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showSetNewPinDialog() {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint("Enter new 4-digit PIN");
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});

        new AlertDialog.Builder(this)
                .setTitle("Set New PIN")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newPin = input.getText().toString();
                    if (newPin.length() == 4) {
                        sharedPreferences.edit().putString("pin", newPin).apply();
                        savedPin = newPin;
                        Toast.makeText(this, "PIN updated successfully", Toast.LENGTH_SHORT).show();
                        etPin.setText("");
                    } else {
                        Toast.makeText(this, "PIN must be 4 digits", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void goToMain() {
        startActivity(new Intent(LoginActivity.this, EmergencyActivity.class));
        finish();
    }
}