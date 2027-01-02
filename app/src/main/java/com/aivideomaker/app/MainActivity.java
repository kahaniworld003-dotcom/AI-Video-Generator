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

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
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
        promptInput.setHint("Video ka prompt likhein (e.g. A puppy running in a park)");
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
        statusText.setText("Ready. Colab URL aur Prompt dalein.");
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

    private void startGeneration() {
        String baseUrl = urlInput.getText().toString().trim();
        String prompt = promptInput.getText().toString().trim();

        if (baseUrl.isEmpty() || prompt.isEmpty()) {
            statusText.setText("Kripya Colab URL aur Prompt dono dalein!");
            return;
        }
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }

        final String endpoint = baseUrl + "/generate";
        generateBtn.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);
        statusText.setText("Video ban raha hai... (2-4 minute wait karein)");

        new Thread(() -> {
            try {
                URL url = new URL(endpoint);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setConnectTimeout(30000);
                conn.setReadTimeout(360000); // 6 minute timeout
                conn.setDoOutput(true);

                JSONObject json = new JSONObject();
                json.put("prompt", prompt);
                json.put("num_frames", 17);
                json.put("num_inference_steps", 15);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(json.toString().getBytes("UTF-8"));
                }

                int code = conn.getResponseCode();
                if (code == 200) {
                    File outFile = new File(getCacheDir(), "ai_video_" + System.currentTimeMillis() + ".mp4");
                    try (InputStream is = conn.getInputStream();
                         FileOutputStream fos = new FileOutputStream(outFile)) {
                        byte[] buf = new byte[8192];
                        int len;
                        while ((len = is.read(buf)) != -1) {
                            fos.write(buf, 0, len);
                        }
                    }

                    new Handler(Looper.getMainLooper()).post(() -> {
                        progressBar.setVisibility(View.GONE);
                        generateBtn.setEnabled(true);
                        statusText.setText("Video ban gaya! Play ho raha hai...");
                        videoView.setVideoURI(Uri.fromFile(outFile));
                        videoView.start();
                    });
                } else {
                    throw new Exception("Server Error Code: " + code);
                }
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
