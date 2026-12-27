package com.example.vpngatefinder;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Button;
import android.graphics.Color;
import android.view.View;
import android.os.Handler;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private List<VpnServer> servers = new ArrayList<>();
    private ServerAdapter adapter;
    private TextView status;
    private Handler handler = new Handler();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(16,16,16,16);
        layout.setBackgroundColor(Color.rgb(20,20,30));

        TextView title = new TextView(this);
        title.setText("VPN GATE FINDER");
        title.setTextSize(24);
        title.setTextColor(Color.WHITE);

        status = new TextView(this);
        status.setText("Ready");
        status.setTextColor(Color.GREEN);

        Button refresh = new Button(this);
        refresh.setText("REFRESH SERVERS");

        ListView list = new ListView(this);

        adapter = new ServerAdapter(this, servers);
        list.setAdapter(adapter);

        refresh.setOnClickListener(v -> loadServers());

        layout.addView(title);
        layout.addView(status);
        layout.addView(refresh);
        layout.addView(list);

        setContentView(layout);
    }

    private void loadServers() {
        status.setText("Loading servers...");

        new Thread(() -> {
            try {
                String data = VpnGateApi.downloadServers();
                List<VpnServer> result =
                    VpnGateParser.parse(data);

                runOnUiThread(() -> {
                    servers.clear();
                    servers.addAll(result);
                    adapter.notifyDataSetChanged();
                    status.setText("Servers: " + servers.size());
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                    status.setText("Error: " + e.getMessage())
                );
            }
        }).start();
    }
}
