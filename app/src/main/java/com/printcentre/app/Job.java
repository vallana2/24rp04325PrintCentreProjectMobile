package com.printcentre.app;

import org.json.JSONObject;

public class Job {
    public int id, pages, copies;
    public String title, mode, status, statusLabel, requesterName, createdAt;
    public boolean cancelled, hasFile;

    public static Job from(JSONObject o) {
        Job j = new Job();
        j.id = o.optInt("id");
        j.title = o.optString("document_title");
        j.pages = o.optInt("page_count");
        j.copies = o.optInt("copies");
        j.mode = o.optString("print_mode");
        j.status = o.optString("status");
        j.statusLabel = o.optString("status_label");
        j.requesterName = o.optString("requester_name");
        j.createdAt = o.optString("created_at");
        j.cancelled = o.optBoolean("cancelled");
        j.hasFile = o.optBoolean("has_file");
        return j;
    }
    public String modeLabel() { return "colour".equals(mode) ? "Colour" : "Black & white"; }
    public int statusColor() {
        if (cancelled) return 0xFF9E9E9E;
        switch (status) {
            case "in_progress": return 0xFFEF6C00;
            case "ready": return 0xFF2E7D32;
            default: return 0xFF1565C0;
        }
    }
}
