package com.example.vpngatefinder;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Button;
import android.view.View;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 24, 24, 24);

        TextView title = new TextView(this);
        title.setText("VPN Gate Finder");
        title.setTextSize(24);
        layout.addView(title);

        TextView info = new TextView(this);
        info.setText("VPN Gate serwerlerini gözlemek üçin taýýar.");
        info.setTextSize(16);
        layout.addView(info);

        Button button = new Button(this);
        button.setText("Serwer sanawyny almak");
        layout.addView(button);

        button.setOnClickListener(v ->
            info.setText("Indiki ädimde serwerleri API-den almak funksiýasyny goşarys.")
        );

        setContentView(layout);
    }
}
