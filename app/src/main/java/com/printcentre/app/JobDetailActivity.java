package com.printcentre.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

/** Job status screen: shows details and the actions allowed for this role and status. */
public class JobDetailActivity extends AppCompatActivity {
    private int jobId;
    private Job job;
    private TextView tvTitle, tvStatus, tvDetails;
    private Button btnOpen, btnAdvance, btnEdit, btnCancel;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_job_detail);
        setTitle("Job status");
        jobId = getIntent().getIntExtra("id", 0);
        tvTitle = findViewById(R.id.tvTitle);
        tvStatus = findViewById(R.id.tvStatus);
        tvDetails = findViewById(R.id.tvDetails);
        btnOpen = findViewById(R.id.btnOpenPdf);
        btnAdvance = findViewById(R.id.btnAdvance);
        btnEdit = findViewById(R.id.btnEdit);
        btnCancel = findViewById(R.id.btnCancel);
        progress = findViewById(R.id.progress);

        btnOpen.setOnClickListener(v -> openPdf());
        btnEdit.setOnClickListener(v ->
                startActivity(new Intent(this, JobFormActivity.class).putExtra("id", jobId)));
        btnCancel.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Cancel job")
                .setMessage("Cancel this print job? It will move to history.")
                .setPositiveButton("Yes, cancel", (d, w) -> call("cancel", null, true))
                .setNegativeButton("No", null)
                .show());
        btnAdvance.setOnClickListener(v -> {
            String next = "pending".equals(job.status) ? "in_progress" : "ready";
            try { call("status", new JSONObject().put("status", next), false); } catch (Exception ignored) { }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        progress.setVisibility(View.VISIBLE);
        try {
            Api.post(this, "get", new JSONObject().put("id", jobId), (ok, json, err) -> {
                progress.setVisibility(View.GONE);
                if (!ok) { Toast.makeText(this, err, Toast.LENGTH_LONG).show(); return; }
                job = Job.from(json.optJSONObject("job"));
                show();
            });
        } catch (Exception e) { progress.setVisibility(View.GONE); }
    }

    private void show() {
        tvTitle.setText(job.title);
        tvStatus.setText("Status: " + job.statusLabel);
        tvStatus.setTextColor(job.statusColor());
        tvDetails.setText("Job #" + job.id
                + "\nRequester: " + job.requesterName
                + "\nPages: " + job.pages
                + "\nCopies: " + job.copies
                + "\nPrint mode: " + job.modeLabel()
                + "\nSubmitted: " + job.createdAt);

        boolean op = Session.isOperator(this);
        boolean active = !job.cancelled;
        btnOpen.setVisibility(job.hasFile ? View.VISIBLE : View.GONE);
        boolean canEdit = !op && active && "pending".equals(job.status);
        btnEdit.setVisibility(canEdit ? View.VISIBLE : View.GONE);
        btnCancel.setVisibility(canEdit ? View.VISIBLE : View.GONE);

        boolean canAdvance = op && active && !"ready".equals(job.status);
        btnAdvance.setVisibility(canAdvance ? View.VISIBLE : View.GONE);
        btnAdvance.setText("pending".equals(job.status) ? "Move to In Progress" : "Mark as Ready");
    }

    private void call(String action, JSONObject extra, boolean finishAfter) {
        progress.setVisibility(View.VISIBLE);
        try {
            JSONObject body = extra == null ? new JSONObject() : extra;
            body.put("id", jobId);
            Api.post(this, action, body, (ok, json, err) -> {
                progress.setVisibility(View.GONE);
                Toast.makeText(this, ok ? json.optString("message") : err, Toast.LENGTH_LONG).show();
                if (ok && finishAfter) finish(); else if (ok) load();
            });
        } catch (Exception e) { progress.setVisibility(View.GONE); }
    }

    private void openPdf() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Api.fileUrl(this, jobId))));
        } catch (Exception e) {
            Toast.makeText(this, "No app available to open the PDF", Toast.LENGTH_LONG).show();
        }
    }
}
