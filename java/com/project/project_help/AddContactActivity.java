package com.project.project_help;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.HashSet;
import java.util.Set;

public class AddContactActivity extends AppCompatActivity {

    EditText etName, etNumber;
    Button btnSave;
    SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_contact);

        etName = findViewById(R.id.etName);
        etNumber = findViewById(R.id.etNumber);
        btnSave = findViewById(R.id.btnSave);
        sharedPreferences = getSharedPreferences("EmergencyContacts", MODE_PRIVATE);

        btnSave.setOnClickListener(v -> saveContact());
    }

    private void saveContact() {
        String name = etName.getText().toString().trim();
        String number = etNumber.getText().toString().trim();

        if (name.isEmpty() || number.isEmpty()) {
            Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        Set<String> contacts = sharedPreferences.getStringSet("contacts", new HashSet<>());
        Set<String> newContacts = new HashSet<>(contacts);
        newContacts.add(name + "|" + number);

        sharedPreferences.edit().putStringSet("contacts", newContacts).apply();
        Toast.makeText(this, "Contact Saved", Toast.LENGTH_SHORT).show();
        finish(); // Back to ContactListActivity
    }
}