package com.example.smartexpensetracker;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.UserProfileChangeRequest;

public class RegisterActivity extends AppCompatActivity {

    EditText etName, etRegEmail, etRegPassword, etConfirmPassword;
    Button btnRegister;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        auth = FirebaseAuth.getInstance();
        etName = findViewById(R.id.etName);
        etRegEmail = findViewById(R.id.etRegEmail);
        etRegPassword = findViewById(R.id.etRegPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnRegister = findViewById(R.id.btnRegister);
        findViewById(R.id.tvLogin).setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        btnRegister.setOnClickListener(v -> {

            String name = etName.getText().toString().trim();
            String email = etRegEmail.getText().toString().trim();
            String password = etRegPassword.getText().toString();
            String confirmPassword = etConfirmPassword.getText().toString();

            if (name.isEmpty()) {
                etName.setError(getString(R.string.auth_name_required));
                return;
            }
            if (!LoginActivity.PatternsCompat.isValidEmail(email)) {
                etRegEmail.setError(getString(R.string.auth_email_invalid));
                return;
            }
            if (password.length() < 6) {
                etRegPassword.setError(getString(R.string.auth_password_short));
                return;
            }
            if (!password.equals(confirmPassword)) {
                etConfirmPassword.setError(getString(R.string.auth_password_mismatch));
                return;
            }

            btnRegister.setEnabled(false);
            auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        if (!task.isSuccessful() || auth.getCurrentUser() == null) {
                            btnRegister.setEnabled(true);
                            String message = task.getException() == null
                                    ? getString(R.string.auth_register_error)
                                    : task.getException().getLocalizedMessage();
                            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                            return;
                        }

                        UserProfileChangeRequest profile =
                                new UserProfileChangeRequest.Builder()
                                        .setDisplayName(name)
                                        .build();
                        auth.getCurrentUser().updateProfile(profile)
                                .addOnCompleteListener(this, profileTask -> {
                                    if (!profileTask.isSuccessful()) {
                                        String message = profileTask.getException() == null
                                                ? getString(R.string.auth_profile_error)
                                                : profileTask.getException().getLocalizedMessage();
                                        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                                    }
                                    SyncScheduler.scheduleForUser(this,
                                            auth.getCurrentUser().getUid());
                                    BudgetCheckScheduler.schedule(this,
                                            auth.getCurrentUser().getUid());
                                    startActivity(new Intent(this, DashboardActivity.class));
                                    finish();
                                });
                    });
        });
    }
}