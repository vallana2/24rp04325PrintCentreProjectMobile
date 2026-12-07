
package com.printcentre.app;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Api {

    public interface Callback {
        void onResult(boolean ok, JSONObject json, String error);
    }

    private static final ExecutorService EX =
            Executors.newFixedThreadPool(3);

    private static final Handler MAIN =
            new Handler(Looper.getMainLooper());

    private static String endpoint(Context c, String action)
            throws Exception {

        return Config.API_URL
                + "?action=" + URLEncoder.encode(action, "UTF-8")
                + "&token=" + URLEncoder.encode(
                Session.token(c), "UTF-8");
    }

    public static String fileUrl(Context c, int id) {
        try {
            return endpoint(c, "file") + "&id=" + id;
        } catch (Exception e) {
            return Config.API_URL;
        }
    }

    // JSON POST REQUEST
    public static void post(
            final Context c,
            final String action,
            final JSONObject body,
            final Callback cb) {

        EX.execute(() -> {

            HttpURLConnection con = null;

            try {
                URL url = new URL(endpoint(c, action));

                con = (HttpURLConnection) url.openConnection();

                con.setConnectTimeout(20000);
                con.setReadTimeout(30000);
                con.setRequestMethod("POST");
                con.setDoOutput(true);
                con.setDoInput(true);
                con.setUseCaches(false);

                con.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8");

                con.setRequestProperty(
                        "Accept",
                        "application/json");

                byte[] data = (body == null ? "{}" : body.toString())
                        .getBytes("UTF-8");

                con.setFixedLengthStreamingMode(data.length);

                try (DataOutputStream out =
                             new DataOutputStream(con.getOutputStream())) {

                    out.write(data);
                    out.flush();
                }

                finish(con, cb);

            } catch (Exception e) {

                String error = "Connection error: "
                        + e.getClass().getSimpleName()
                        + " - " + e.getMessage();

                deliver(cb, false, null, error);

            } finally {
                if (con != null) {
                    con.disconnect();
                }
            }
        });
    }

    // FILE UPLOAD REQUEST
    public static void upload(
            final Context c,
            final String action,
            final Map<String, String> fields,
            final Uri file,
            final Callback cb) {

        EX.execute(() -> {

            HttpURLConnection con = null;

            try {
                String boundary =
                        "----PrintBoundary" + System.currentTimeMillis();

                URL url = new URL(endpoint(c, action));

                con = (HttpURLConnection) url.openConnection();

                con.setConnectTimeout(20000);
                con.setReadTimeout(60000);
                con.setRequestMethod("POST");
                con.setDoOutput(true);
                con.setDoInput(true);
                con.setUseCaches(false);
                con.setChunkedStreamingMode(0);

                con.setRequestProperty(
                        "Content-Type",
                        "multipart/form-data; boundary=" + boundary);

                con.setRequestProperty(
                        "Accept",
                        "application/json");

                try (DataOutputStream out =
                             new DataOutputStream(con.getOutputStream())) {

                    for (Map.Entry<String, String> e : fields.entrySet()) {

                        out.writeBytes("--" + boundary + "\r\n");

                        out.writeBytes(
                                "Content-Disposition: form-data; name=\""
                                        + e.getKey() + "\"\r\n\r\n");

                        out.write(e.getValue().getBytes("UTF-8"));
                        out.writeBytes("\r\n");
                    }

                    if (file != null) {

                        String name = displayName(c, file)
                                .replaceAll("[^A-Za-z0-9_.-]", "_");

                        out.writeBytes("--" + boundary + "\r\n");

                        out.writeBytes(
                                "Content-Disposition: form-data; name=\"pdf\"; filename=\""
                                        + name + "\"\r\n");

                        out.writeBytes(
                                "Content-Type: application/pdf\r\n\r\n");

                        try (InputStream in =
                                     c.getContentResolver().openInputStream(file)) {

                            if (in == null) {
                                throw new Exception(
                                        "Cannot open selected PDF file");
                            }

                            byte[] buffer = new byte[8192];
                            int n;

                            while ((n = in.read(buffer)) != -1) {
                                out.write(buffer, 0, n);
                            }
                        }

                        out.writeBytes("\r\n");
                    }

                    out.writeBytes("--" + boundary + "--\r\n");
                    out.flush();
                }

                finish(con, cb);

            } catch (Exception e) {

                String error = "Upload error: "
                        + e.getClass().getSimpleName()
                        + " - " + e.getMessage();

                deliver(cb, false, null, error);

            } finally {
                if (con != null) {
                    con.disconnect();
                }
            }
        });
    }

    // GET FILE NAME
    public static String displayName(Context c, Uri uri) {

        String name = "document.pdf";

        try (Cursor cur = c.getContentResolver().query(
                uri, null, null, null, null)) {

            if (cur != null && cur.moveToFirst()) {

                int i = cur.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME);

                if (i >= 0) {
                    name = cur.getString(i);
                }
            }

        } catch (Exception ignored) {
        }

        return name;
    }

    // READ SERVER RESPONSE
    private static void finish(
            HttpURLConnection con,
            Callback cb) throws Exception {

        int code = con.getResponseCode();

        InputStream is = code >= 400
                ? con.getErrorStream()
                : con.getInputStream();

        String response = "";

        if (is != null) {

            try (InputStream input = is;
                 ByteArrayOutputStream bos =
                         new ByteArrayOutputStream()) {

                byte[] buffer = new byte[4096];
                int n;

                while ((n = input.read(buffer)) != -1) {
                    bos.write(buffer, 0, n);
                }

                response = bos.toString("UTF-8");
            }
        }

        JSONObject json;

        try {
            json = new JSONObject(response);
        } catch (Exception e) {

            deliver(
                    cb,
                    false,
                    null,
                    "Invalid server response. HTTP "
                            + code + ": " + response);
            return;
        }

        boolean success = code >= 200 && code < 300
                && json.optBoolean("success", false);

        deliver(
                cb,
                success,
                json,
                success ? null :
                        json.optString("message",
                                "Server error. HTTP " + code));
    }

    // RETURN RESULT TO MAIN THREAD
    private static void deliver(
            final Callback cb,
            final boolean ok,
            final JSONObject json,
            final String error) {

        MAIN.post(() -> cb.onResult(ok, json, error));
    }
}
