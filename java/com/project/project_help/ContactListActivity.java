package com.project.project_help;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class ContactListActivity extends AppCompatActivity {

    RecyclerView recyclerContacts;
    Button btnAddContact;
    ContactAdapter adapter;
    ArrayList<String> contactList;
    SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contact_list);

        recyclerContacts = findViewById(R.id.recyclerContacts);
        btnAddContact = findViewById(R.id.btnAddContact);
        sharedPreferences = getSharedPreferences("EmergencyContacts", MODE_PRIVATE);

        loadContacts();

        btnAddContact.setOnClickListener(v -> {
            startActivity(new Intent(ContactListActivity.this, AddContactActivity.class));
        });
    }

    private void loadContacts() {
        Set<String> contacts = sharedPreferences.getStringSet("contacts", new HashSet<>());
        contactList = new ArrayList<>(contacts);

        adapter = new ContactAdapter(contactList, this::deleteContact);
        recyclerContacts.setLayoutManager(new GridLayoutManager(this, 2)); // 2 per row
        recyclerContacts.setAdapter(adapter);
    }

    private void deleteContact(int position) {
        contactList.remove(position);
        Set<String> set = new HashSet<>(contactList);
        sharedPreferences.edit().putStringSet("contacts", set).apply();
        adapter.notifyItemRemoved(position);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadContacts();
    }
}