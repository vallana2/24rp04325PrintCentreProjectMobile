package com.printcentre.app;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** Submit a new job, or edit a pending one (when started with an "id" extra). */
public class JobFormActivity extends AppCompatActivity {
    private static final String[] MODE_LABELS = {"Black and white", "Colour"};
    private static final String[] MODE_VALUES = {"black_and_white", "colour"};

    private EditText etTitle, etPages, etCopies;
    private Spinner spMode;
    private TextView tvFile;
    private Button btnSave;
    private ProgressBar progress;
    private Uri pdfUri;
    private int editId = 0;

    private final ActivityResultLauncher<String[]> picker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    pdfUri = uri;
                    tvFile.setText("Selected: " + Api.displayName(this, uri));
                }
            });

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_job_form);
        etTitle = findViewById(R.id.etTitle);
        etPages = findViewById(R.id.etPages);
        etCopies = findViewById(R.id.etCopies);
        spMode = findViewById(R.id.spMode);
        tvFile = findViewById(R.id.tvFile);
        btnSave = findViewById(R.id.btnSave);
        progress = findViewById(R.id.progress);
        spMode.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, MODE_LABELS));

        editId = getIntent().getIntExtra("id", 0);
        setTitle(editId > 0 ? "Edit print job" : "New print job");
        if (editId > 0) {
            btnSave.setText("Save changes");
            tvFile.setText("Keep current PDF, or choose a new one to replace it");
            loadExisting();
        }
        findViewById(R.id.btnPick).setOnClickListener(v -> picker.launch(new String[]{"application/pdf"}));
        btnSave.setOnClickListener(v -> save());
    }

    private void loadExisting() {
        try {
            Api.post(this, "get", new JSONObject().put("id", editId), (ok, json, err) -> {
                if (!ok) { Toast.makeText(this, err, Toast.LENGTH_LONG).show(); return; }
                Job j = Job.from(json.optJSONObject("job"));
                etTitle.setText(j.title);
                etPages.setText(String.valueOf(j.pages));
                etCopies.setText(String.valueOf(j.copies));
                spMode.setSelection("colour".equals(j.mode) ? 1 : 0);
            });
        } catch (Exception ignored) { }
    }

    private void save() {
        String title = etTitle.getText().toString().trim();
        String pages = etPages.getText().toString().trim();
        String copies = etCopies.getText().toString().trim();
        if (title.isEmpty()) { etTitle.setError("Enter a document title"); return; }
        if (pages.isEmpty() || Integer.parseInt(pages) < 1) { etPages.setError("Enter a valid page count"); return; }
        if (copies.isEmpty() || Integer.parseInt(copies) < 1) { etCopies.setError("Enter number of copies"); return; }
        if (editId == 0 && pdfUri == null) { Toast.makeText(this, "Please choose a PDF file", Toast.LENGTH_LONG).show(); return; }

        Map<String, String> f = new HashMap<>();
        f.put("title", title);
        f.put("page_count", pages);
        f.put("copies", copies);
        f.put("print_mode", MODE_VALUES[spMode.getSelectedItemPosition()]);
        if (editId > 0) f.put("id", String.valueOf(editId));

        progress.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);
        Api.upload(this, editId > 0 ? "update" : "create", f, pdfUri, (ok, json, err) -> {
            progress.setVisibility(View.GONE);
            btnSave.setEnabled(true);
            if (!ok) { Toast.makeText(this, err, Toast.LENGTH_LONG).show(); return; }
            new AlertDialog.Builder(this)
                    .setTitle("Success")
                    .setMessage(json.optString("message"))
                    .setCancelable(false)
                    .setPositiveButton("OK", (d, w) -> finish())
                    .show();
        });
    }
}
