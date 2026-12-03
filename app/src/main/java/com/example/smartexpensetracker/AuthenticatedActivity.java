package com.example.smartexpensetracker;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

abstract class AuthenticatedActivity extends AppCompatActivity {
    protected boolean requireAuthentication() {
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            return true;
        }
        startActivity(new Intent(this, LoginActivity.class));
        finish();
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }
}
