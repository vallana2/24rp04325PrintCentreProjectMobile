package com.printcentre.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class JobListActivity extends AppCompatActivity {
    private final List<Job> jobs = new ArrayList<>();
    private ArrayAdapter<Job> adapter;
    private ProgressBar progress;
    private TextView tvEmpty;
    private String scope;
    private boolean operator;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_job_list);
        scope = getIntent().getStringExtra("scope");
        if (scope == null) scope = "active";
        operator = Session.isOperator(this);
        setTitle(scope.equals("history") ? "Cancelled history" : (operator ? "Active jobs" : "My print jobs"));

        progress = findViewById(R.id.progress);
        tvEmpty = findViewById(R.id.tvEmpty);
        ListView lv = findViewById(R.id.listJobs);
        adapter = new ArrayAdapter<Job>(this, 0, jobs) {
            @Override
            public View getView(int pos, View v, ViewGroup parent) {
                if (v == null) v = LayoutInflater.from(getContext()).inflate(R.layout.item_job, parent, false);
                Job j = getItem(pos);
                ((TextView) v.findViewById(R.id.tvTitle)).setText(j.title);
                String info = "#" + j.id + " · " + j.pages + " pages × " + j.copies + " copies · " + j.modeLabel();
                if (operator) info += "\nRequested by " + j.requesterName;
                ((TextView) v.findViewById(R.id.tvInfo)).setText(info);
                TextView st = v.findViewById(R.id.tvStatus);
                st.setText(j.statusLabel);
                st.setTextColor(j.statusColor());
                return v;
            }
        };
        lv.setAdapter(adapter);
        lv.setOnItemClickListener((p, v, pos, id) ->
                startActivity(new Intent(this, JobDetailActivity.class).putExtra("id", jobs.get(pos).id)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        progress.setVisibility(View.VISIBLE);
        try {
            Api.post(this, "list", new JSONObject().put("scope", scope), (ok, json, err) -> {
                progress.setVisibility(View.GONE);
                if (!ok) { Toast.makeText(this, err, Toast.LENGTH_LONG).show(); return; }
                jobs.clear();
                JSONArray arr = json.optJSONArray("jobs");
                for (int i = 0; arr != null && i < arr.length(); i++) jobs.add(Job.from(arr.optJSONObject(i)));
                adapter.notifyDataSetChanged();
                tvEmpty.setVisibility(jobs.isEmpty() ? View.VISIBLE : View.GONE);
            });
        } catch (Exception e) { progress.setVisibility(View.GONE); }
    }
}
