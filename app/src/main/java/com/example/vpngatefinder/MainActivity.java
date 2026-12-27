
package com.example.vpngatefinder;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Button;
import android.widget.Toast;
import android.graphics.Color;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private static final int PICK_CSV_FILE = 1001;

    private List<VpnServer> servers = new ArrayList<>();
    private ServerAdapter adapter;
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(16, 16, 16, 16);
        layout.setBackgroundColor(Color.rgb(20, 20, 30));

        TextView title = new TextView(this);
        title.setText("VPN GATE FINDER");
        title.setTextSize(24);
        title.setTextColor(Color.WHITE);

        status = new TextView(this);
        status.setText("CSV faýly import et");
        status.setTextColor(Color.GREEN);
        status.setPadding(0, 12, 0, 12);

        Button importButton = new Button(this);
        importButton.setText("IMPORT CSV FILE");
        importButton.setOnClickListener(v -> chooseCsvFile());

        Button refresh = new Button(this);
        refresh.setText("REFRESH SERVERS");
        refresh.setOnClickListener(v -> loadServers());

        ListView list = new ListView(this);
        adapter = new ServerAdapter(this, servers);
        list.setAdapter(adapter);

        layout.addView(title);
        layout.addView(status);
        layout.addView(importButton);
        layout.addView(refresh);
        layout.addView(list, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(layout);
    }

    private void chooseCsvFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, PICK_CSV_FILE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_CSV_FILE &&
                resultCode == RESULT_OK && data != null) {

            Uri uri = data.getData();
            if (uri != null) {
                importCsv(uri);
            }
        }
    }

    private void importCsv(Uri uri) {
        status.setText("CSV faýly okalýar...");

        new Thread(() -> {
            try {
                StringBuilder content = new StringBuilder();

                InputStream input = getContentResolver()
                        .openInputStream(uri);

                if (input == null) {
                    throw new Exception("Faýly açyp bolmady");
                }

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(
                                input, StandardCharsets.UTF_8));

                String line;
                while ((line = reader.readLine()) != null) {
                    content.append(line).append("\n");
                }

                reader.close();
                input.close();

                List<VpnServer> result =
                        VpnGateParser.parse(content.toString());

                runOnUiThread(() -> {
                    servers.clear();
                    servers.addAll(result);
                    adapter.notifyDataSetChanged();

                    if (result.isEmpty()) {
                        status.setText("CSV okaldy, ýöne serwer tapylmady.");
                        Toast.makeText(this,
                                "CSV formatyny barla",
                                Toast.LENGTH_LONG).show();
                    } else {
                        status.setText("Import edildi: "
                                + result.size() + " serwer");
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    status.setText("Import ýalňyşlygy: "
                            + e.getMessage());
                    Toast.makeText(this,
                            "CSV faýlyny okap bolmady",
                            Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void loadServers() {
        status.setText("Loading servers...");

        new Thread(() -> {
            try {
                String data = VpnGateApi.downloadServers();
                List<VpnServer> result = VpnGateParser.parse(data);

                runOnUiThread(() -> {
                    servers.clear();
                    servers.addAll(result);
                    adapter.notifyDataSetChanged();
                    status.setText("Servers: " + servers.size());
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        status.setText("API error: " + e.getMessage()));
            }
        }).start();
    }
}
