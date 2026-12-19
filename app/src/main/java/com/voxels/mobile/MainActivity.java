package com.voxels.mobile;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(Color.rgb(12, 13, 20));
        layout.setPadding(32, 32, 32, 32);

        TextView title = new TextView(this);
        title.setText("VOXELS");
        title.setTextColor(Color.WHITE);
        title.setTextSize(34);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);

        TextView message = new TextView(this);
        message.setText("Hello from VOXELS!");
        message.setTextColor(Color.rgb(190, 195, 215));
        message.setTextSize(18);
        message.setGravity(Gravity.CENTER);
        message.setPadding(0, 16, 0, 0);

        layout.addView(title);
        layout.addView(message);
        setContentView(layout);
    }
}
