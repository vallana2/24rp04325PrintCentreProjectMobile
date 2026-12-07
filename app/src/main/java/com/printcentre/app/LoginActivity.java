
package com.printcentre.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

public class LoginActivity extends AppCompatActivity {

    private EditText etUsername, etPassword;
    private Button btnLogin;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        if (!Session.token(this).isEmpty()) {
            startActivity(new Intent(this, DashboardActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);
        setTitle("Sign in");

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progress = findViewById(R.id.progress);

        btnLogin.setOnClickListener(v -> login());
    }

    private void login() {

        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (username.isEmpty()) {
            etUsername.setError("Enter your username");
            return;
        }

        if (password.isEmpty()) {
            etPassword.setError("Enter your password");
            return;
        }

        busy(true);

        try {

            JSONObject body = new JSONObject();
            body.put("username", username);
            body.put("password", password);

            Api.post(this, "login", body, (ok, json, err) -> {

                busy(false);

                if (!ok) {
                    Toast.makeText(
                            LoginActivity.this,
                            err != null ? err : "Login request failed",
                            Toast.LENGTH_LONG
                    ).show();
                    return;
                }

                if (json == null) {
                    Toast.makeText(
                            LoginActivity.this,
                            "Empty response from server",
                            Toast.LENGTH_LONG
                    ).show();
                    return;
                }

                JSONObject user = json.optJSONObject("user");

                if (user == null) {
                    Toast.makeText(
                            LoginActivity.this,
                            "User information missing in API response",
                            Toast.LENGTH_LONG
                    ).show();
                    return;
                }

                String token = json.optString("token");
                String fullName = user.optString("full_name");
                String role = user.optString("role");

                if (token.isEmpty()) {
                    Toast.makeText(
                            LoginActivity.this,
                            "Login token missing from server response",
                            Toast.LENGTH_LONG
                    ).show();
                    return;
                }

                Session.save(this, token, fullName, role);

                Toast.makeText(
                        LoginActivity.this,
                        "Login successful",
                        Toast.LENGTH_SHORT
                ).show();

                startActivity(new Intent(
                        LoginActivity.this,
                        DashboardActivity.class
                ));

                finish();
            });

        } catch (Exception e) {

            busy(false);

            Toast.makeText(
                    this,
                    "Error: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void busy(boolean isBusy) {

        progress.setVisibility(
                isBusy ? View.VISIBLE : View.GONE
        );

        btnLogin.setEnabled(!isBusy);
    }
}
