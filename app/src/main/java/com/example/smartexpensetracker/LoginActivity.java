package com.example.smartexpensetracker;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

import java.util.regex.Pattern;

public class LoginActivity extends AppCompatActivity {

    EditText etEmail, etPassword;
    Button btnLogin;
    TextView tvRegister, tvForgotPassword;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        auth = FirebaseAuth.getInstance();
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegister = findViewById(R.id.tvRegister);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);

        tvRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
        tvForgotPassword.setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));

        btnLogin.setOnClickListener(v -> {

            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString();

            if (!PatternsCompat.isValidEmail(email)) {
                etEmail.setError(getString(R.string.auth_email_invalid));
                return;
            }
            if (password.isEmpty()) {
                etPassword.setError(getString(R.string.auth_password_required));
                return;
            }

            btnLogin.setEnabled(false);
            auth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        btnLogin.setEnabled(true);
                        if (task.isSuccessful() && auth.getCurrentUser() != null) {
                            SyncScheduler.scheduleForUser(this, auth.getCurrentUser().getUid());
                            BudgetCheckScheduler.schedule(this, auth.getCurrentUser().getUid());
                            startActivity(new Intent(this, DashboardActivity.class));
                            finish();
                        } else {
                            String message = task.getException() == null
                                    ? getString(R.string.auth_signin_error)
                                    : task.getException().getLocalizedMessage();
                            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }

    static final class PatternsCompat {
        private PatternsCompat() {
        }

        static boolean isValidEmail(String email) {
            return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches();
        }
    }
}