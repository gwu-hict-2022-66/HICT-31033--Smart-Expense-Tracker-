package com.example.smartexpensetracker;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {
    private EditText emailField;
    private Button resetButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        emailField = findViewById(R.id.etResetEmail);
        resetButton = findViewById(R.id.btnSendResetEmail);
        resetButton.setOnClickListener(v -> sendResetEmail());
    }

    private void sendResetEmail() {
        String email = emailField.getText().toString().trim();
        if (!LoginActivity.PatternsCompat.isValidEmail(email)) {
            emailField.setError(getString(R.string.auth_email_invalid));
            return;
        }

        resetButton.setEnabled(false);
        FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                .addOnCompleteListener(this, task -> {
                    resetButton.setEnabled(true);
                    String message = task.isSuccessful()
                            ? getString(R.string.password_reset_sent)
                            : task.getException() == null
                                    ? getString(R.string.password_reset_error)
                                    : task.getException().getLocalizedMessage();
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                    if (task.isSuccessful()) {
                        finish();
                    }
                });
    }
}
