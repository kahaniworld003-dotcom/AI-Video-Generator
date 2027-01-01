package com.aivideomaker.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Activity {
    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setPadding(25, 40, 25, 25);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("AI VIDEO MAKER");
        title.setTextSize(28);
        title.setTextColor(Color.BLACK);
        layout.addView(title);

        TextView info = new TextView(this);
        info.setText("Create videos from your imagination");
        info.setTextSize(16);
        layout.addView(info);

        EditText prompt = new EditText(this);
        prompt.setHint("Write your video prompt here...");
        prompt.setMinLines(4);
        layout.addView(prompt);

        Button generate = new Button(this);
        generate.setText("GENERATE VIDEO");
        layout.addView(generate);

        TextView status = new TextView(this);
        status.setText("AI video server connection pending");
        status.setTextSize(14);
        layout.addView(status);

        generate.setOnClickListener(v -> {
            if (prompt.getText().toString().trim().isEmpty()) {
                status.setText("Please enter a video prompt");
            } else {
                status.setText("Backend GPU server is not connected yet.");
            }
        });

        setContentView(layout);
    }
}
