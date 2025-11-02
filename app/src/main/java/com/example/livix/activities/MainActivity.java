package com.example.livix.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AppCompatActivity;

import android.view.View;
import android.widget.*;

import com.example.livix.R;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends AppCompatActivity {

    EditText etEmail, etPassword;
    Button btnLogin;
    Spinner spinnerUserType;
    FirebaseAuth auth;

    String[] userTypes = {"Resident", "Guard", "Committee Member"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() != null) {

            SharedPreferences prefs = getSharedPreferences("UserData", MODE_PRIVATE);
            String userType = prefs.getString("userType", "");

            switch (userType) {
                case "Resident":
                    startActivity(new Intent(MainActivity.this, ResidentDashboard.class));
                    break;
                case "Guard":
                    startActivity(new Intent(MainActivity.this, GuardDashboard.class));
                    break;
                case "Committee Member":
                    startActivity(new Intent(MainActivity.this, CommitteeDashboard.class));
                    break;
                default:
                    // If no role found, go to login
                    startActivity(new Intent(MainActivity.this, MainActivity.class));
            }

            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        FirebaseApp.initializeApp(this);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        spinnerUserType = findViewById(R.id.spinnerUserType);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, userTypes);
        spinnerUserType.setAdapter(adapter);

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                String email = etEmail.getText().toString();
                String pass = etPassword.getText().toString();
                String userType = spinnerUserType.getSelectedItem().toString();

                if(email.isEmpty() || pass.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Fill all fields", Toast.LENGTH_SHORT).show();
                    return;
                }

                auth.signInWithEmailAndPassword(email, pass)
                        .addOnSuccessListener(authResult -> {

                            SharedPreferences prefs = getSharedPreferences("UserData", MODE_PRIVATE);
                            prefs.edit().putString("userType", userType).apply();

                            Toast.makeText(MainActivity.this, "Login Successful", Toast.LENGTH_SHORT).show();

                            // Here redirect based on user type
                            switch (userType) {
                                case "Resident":
                                    startActivity(new Intent(MainActivity.this, ResidentDashboard.class));
                                    break;
                                case "Guard":
                                    startActivity(new Intent(MainActivity.this, GuardDashboard.class));
                                    break;
                                case "Committee Member":
                                    startActivity(new Intent(MainActivity.this, CommitteeDashboard.class));
                                    break;
                            }
                            finish();
                        })
                        .addOnFailureListener(e ->
                                Toast.makeText(MainActivity.this, "Login Failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }
}


