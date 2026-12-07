package com.printcentre.app;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

public class RegisterActivity extends AppCompatActivity {
    private EditText etName, etUser, etPass;
    private Button btn;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_register);
        setTitle("Register staff requester");
        etName = findViewById(R.id.etFullName);
        etUser = findViewById(R.id.etUsername);
        etPass = findViewById(R.id.etPassword);
        btn = findViewById(R.id.btnRegister);
        progress = findViewById(R.id.progress);
        btn.setOnClickListener(v -> register());
    }

    private void register() {
        String n = etName.getText().toString().trim();
        String u = etUser.getText().toString().trim();
        String p = etPass.getText().toString();
        if (n.isEmpty()) { etName.setError("Enter full name"); return; }
        if (u.length() < 3) { etUser.setError("Username must be at least 3 characters"); return; }
        if (p.length() < 6) { etPass.setError("Password must be at least 6 characters"); return; }
        progress.setVisibility(View.VISIBLE);
        btn.setEnabled(false);
        try {
            JSONObject body = new JSONObject().put("full_name", n).put("username", u).put("password", p);
            Api.post(this, "register", body, (ok, json, err) -> {
                progress.setVisibility(View.GONE);
                btn.setEnabled(true);
                if (!ok) { Toast.makeText(this, err, Toast.LENGTH_LONG).show(); return; }
                new AlertDialog.Builder(this).setTitle("Success").setMessage(json.optString("message"))
                        .setPositiveButton("OK", (d, w) -> finish()).show();
            });
        } catch (Exception e) { progress.setVisibility(View.GONE); btn.setEnabled(true); }
    }
}
