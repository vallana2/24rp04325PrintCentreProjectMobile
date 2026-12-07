package com.printcentre.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/** One dashboard for both roles; it shows only the actions allowed for the signed-in user. */
public class DashboardActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Session.token(this).isEmpty()) { goLogin(); return; }
        setContentView(R.layout.activity_dashboard);
        setTitle("Dashboard");

        boolean op = Session.isOperator(this);
        ((TextView) findViewById(R.id.tvWelcome)).setText("Welcome, " + Session.name(this));
        ((TextView) findViewById(R.id.tvRole)).setText(op ? "Role: Print operator" : "Role: Staff requester");

        Button newJob = findViewById(R.id.btnNewJob);
        Button myJobs = findViewById(R.id.btnMyJobs);
        Button active = findViewById(R.id.btnActive);
        Button history = findViewById(R.id.btnHistory);
        Button register = findViewById(R.id.btnRegister);

        newJob.setVisibility(op ? View.GONE : View.VISIBLE);
        myJobs.setVisibility(op ? View.GONE : View.VISIBLE);
        active.setVisibility(op ? View.VISIBLE : View.GONE);
        history.setVisibility(op ? View.VISIBLE : View.GONE);
        register.setVisibility(op ? View.VISIBLE : View.GONE);

        newJob.setOnClickListener(v -> startActivity(new Intent(this, JobFormActivity.class)));
        myJobs.setOnClickListener(v -> list("active"));
        active.setOnClickListener(v -> list("active"));
        history.setOnClickListener(v -> list("history"));
        register.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
        findViewById(R.id.btnLogout).setOnClickListener(v -> { Session.clear(this); goLogin(); });
    }

    private void list(String scope) {
        startActivity(new Intent(this, JobListActivity.class).putExtra("scope", scope));
    }

    private void goLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
