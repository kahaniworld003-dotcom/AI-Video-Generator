package com.aivideomaker.app;

import android.app.Activity;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.VideoView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {

    private EditText urlInput, promptInput;
    private Button generateBtn;
    private TextView statusText;
    private ProgressBar progressBar;
    private VideoView videoView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#0D1117"));

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 60, 40, 60);

        TextView title = new TextView(this);
        title.setText("AI Video Generator");
        title.setTextSize(24);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 40);
        layout.addView(title);

        urlInput = new EditText(this);
        urlInput.setHint("Colab Public URL paste karein (https://...trycloudflare.com)");
        urlInput.setHintTextColor(Color.GRAY);
        urlInput.setTextColor(Color.WHITE);
        urlInput.setBackgroundColor(Color.parseColor("#161B22"));
        urlInput.setPadding(30, 30, 30, 30);
        layout.addView(urlInput);

        View spacer1 = new View(this);
        spacer1.setLayoutParams(new LinearLayout.LayoutParams(1, 30));
        layout.addView(spacer1);

        promptInput = new EditText(this);
        promptInput.setHint("Video ka prompt likhein");
        promptInput.setHintTextColor(Color.GRAY);
        promptInput.setTextColor(Color.WHITE);
        promptInput.setBackgroundColor(Color.parseColor("#161B22"));
        promptInput.setPadding(30, 30, 30, 30);
        promptInput.setMinLines(3);
        layout.addView(promptInput);

        View spacer2 = new View(this);
        spacer2.setLayoutParams(new LinearLayout.LayoutParams(1, 40));
        layout.addView(spacer2);

        generateBtn = new Button(this);
        generateBtn.setText("Generate Video");
        generateBtn.setBackgroundColor(Color.parseColor("#2563EB"));
        generateBtn.setTextColor(Color.WHITE);
        layout.addView(generateBtn);

        progressBar = new ProgressBar(this);
        progressBar.setVisibility(View.GONE);
        layout.addView(progressBar);

        statusText = new TextView(this);
        statusText.setText("Ready. Naya Colab URL aur Prompt dalein.");
        statusText.setTextColor(Color.LTGRAY);
        statusText.setPadding(0, 30, 0, 30);
        layout.addView(statusText);

        videoView = new VideoView(this);
        LinearLayout.LayoutParams videoParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 700);
        videoView.setLayoutParams(videoParams);
        MediaController mediaController = new MediaController(this);
        mediaController.setAnchorView(videoView);
        videoView.setMediaController(mediaController);
        layout.addView(videoView);

        scrollView.addView(layout);
        setContentView(scrollView);

        generateBtn.setOnClickListener(v -> startGeneration());
    }

    private void updateStatus(String msg) {
        new Handler(Looper.getMainLooper()).post(() -> statusText.setText(msg));
    }

    private String readStream(InputStream is) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(is));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        return sb.toString();
    }

    private void startGeneration() {
        String rawUrl = urlInput.getText().toString().trim();
        String prompt = promptInput.getText().toString().trim();

        if (rawUrl.isEmpty() || prompt.isEmpty()) {
            statusText.setText("Kripya Colab URL aur Prompt dono dalein!");
            return;
        }
        if (rawUrl.endsWith("/")) rawUrl = rawUrl.substring(0, rawUrl.length() - 1);
        final String baseUrl = rawUrl;

        generateBtn.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        statusText.setText("Job start ho raha hai...");

        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(baseUrl + "/generate").openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setConnectTimeout(30000);
                conn.setReadTimeout(30000);
                conn.setDoOutput(true);

                JSONObject reqJson = new JSONObject();
                reqJson.put("prompt", prompt);
                reqJson.put("num_frames", 17);
                reqJson.put("num_inference_steps", 15);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(reqJson.toString().getBytes("UTF-8"));
                }

                if (conn.getResponseCode() != 200) {
                    throw new Exception("Start Error Code: " + conn.getResponseCode());
                }

                String jobId = new JSONObject(readStream(conn.getInputStream())).getString("job_id");
                int seconds = 0;

                while (true) {
                    Thread.sleep(5000);
                    seconds += 5;
                    updateStatus("Video ban raha hai... (" + seconds + "s)");

                    HttpURLConnection statusConn = (HttpURLConnection) new URL(baseUrl + "/status/" + jobId).openConnection();
                    statusConn.setRequestMethod("GET");
                    statusConn.setConnectTimeout(15000);
                    statusConn.setReadTimeout(15000);

                    if (statusConn.getResponseCode() == 200) {
                        JSONObject stJson = new JSONObject(readStream(statusConn.getInputStream()));
                        String st = stJson.getString("status");
                        if ("done".equals(st)) {
                            break;
                        } else if ("error".equals(st)) {
                            throw new Exception("Colab Error: " + stJson.optString("detail"));
                        }
                    }
                }

                updateStatus("Video download ho raha hai...");
                HttpURLConnection dlConn = (HttpURLConnection) new URL(baseUrl + "/download/" + jobId).openConnection();
                dlConn.setRequestMethod("GET");
                dlConn.setConnectTimeout(30000);
                dlConn.setReadTimeout(60000);

                File outFile = new File(getCacheDir(), "ai_video_" + System.currentTimeMillis() + ".mp4");
                try (InputStream is = dlConn.getInputStream();
                     FileOutputStream fos = new FileOutputStream(outFile)) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = is.read(buf)) != -1) fos.write(buf, 0, len);
                }

                new Handler(Looper.getMainLooper()).post(() -> {
                    progressBar.setVisibility(View.GONE);
                    generateBtn.setEnabled(true);
                    statusText.setText("🎉 Video ban gaya! Play ho raha hai...");
                    videoView.setVideoURI(Uri.fromFile(outFile));
                    videoView.start();
                });

            } catch (Exception e) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    progressBar.setVisibility(View.GONE);
                    generateBtn.setEnabled(true);
                    statusText.setText("Error: " + e.getMessage());
                });
            }
        }).start();
    }
}
