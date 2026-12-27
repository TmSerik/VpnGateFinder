
package com.example.vpngatefinder;

import android.app.Activity;
import android.app.DownloadManager;
import android.os.Bundle;
import android.os.Environment;
import android.content.Intent;
import android.net.Uri;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Button;
import android.graphics.Color;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class MainActivity extends Activity {

    private static final int PICK_CSV_FILE = 1001;

    private List<VpnServer> servers = new ArrayList<>();
    private ServerAdapter adapter;

    private TextView status;
    private TextView poolInfo;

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

        poolInfo = new TextView(this);
        poolInfo.setText("POOL: Not loaded");
        poolInfo.setTextColor(Color.CYAN);
        poolInfo.setPadding(0, 8, 0, 8);
        poolInfo.setTextSize(13);

        status = new TextView(this);
        status.setText("Ready");
        status.setTextColor(Color.GREEN);
        status.setPadding(0, 8, 0, 12);

        Button poolButton = new Button(this);
        poolButton.setText("LOAD / REFRESH 5000 SERVER POOL");
        poolButton.setOnClickListener(v -> loadPoolServers());

        Button downloadButton = new Button(this);
        downloadButton.setText("DOWNLOAD CSV");
        downloadButton.setOnClickListener(v -> downloadCsv());

        Button importButton = new Button(this);
        importButton.setText("IMPORT CSV FILE");
        importButton.setOnClickListener(v -> chooseCsvFile());

        Button refresh = new Button(this);
        refresh.setText("REFRESH OFFICIAL CSV");
        refresh.setOnClickListener(v -> loadServers());

        Button pingButton = new Button(this);
        pingButton.setText("PING BARLA");
        pingButton.setOnClickListener(v -> checkPings());

        ListView list = new ListView(this);
        adapter = new ServerAdapter(this, servers);
        list.setAdapter(adapter);

        layout.addView(title);
        layout.addView(poolInfo);
        layout.addView(status);
        layout.addView(poolButton);
        layout.addView(downloadButton);
        layout.addView(importButton);
        layout.addView(refresh);
        layout.addView(pingButton);

        layout.addView(list, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(layout);
    }

    private String formatTime(String value) {
        if (value == null || value.isEmpty()) {
            return "Unknown";
        }

        return value.replace("T", " ").replace("Z", " UTC");
    }

    private String currentTime() {
        SimpleDateFormat format = new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss", Locale.getDefault());

        format.setTimeZone(TimeZone.getDefault());

        return format.format(new Date());
    }

    private void loadPoolServers() {
        status.setText("Downloading VPN Gate Pool...");

        poolInfo.setText("POOL: Loading...");

        new Thread(() -> {
            try {
                String data = VpnGateApi.downloadPoolServers();

                JSONObject root = new JSONObject(data);

                String sourceTime =
                        root.optString("source_fetched_at", "Unknown");

                List<VpnServer> result =
                        VpnGateParser.parsePool(data);

                String loadedTime = currentTime();

                runOnUiThread(() -> {
                    servers.clear();
                    servers.addAll(result);
                    adapter.notifyDataSetChanged();

                    poolInfo.setText(
                            "POOL SERVERS: " + result.size() +
                            "\nSOURCE UPDATED: " + formatTime(sourceTime) +
                            "\nLOADED ON DEVICE: " + loadedTime
                    );

                    status.setText(
                            result.isEmpty()
                            ? "No servers found!"
                            : "Pool loaded: " + result.size() + " servers"
                    );

                    Toast.makeText(this,
                            "Pool: " + result.size() + " servers",
                            Toast.LENGTH_LONG).show();
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    status.setText(
                            "Pool error: " + e.getMessage());
                    poolInfo.setText("POOL: Update failed");
                });
            }
        }).start();
    }

    private boolean isVpnActive() {
        try {
            ConnectivityManager cm =
                    (ConnectivityManager) getSystemService(
                            CONNECTIVITY_SERVICE);

            for (Network network : cm.getAllNetworks()) {
                NetworkCapabilities caps =
                        cm.getNetworkCapabilities(network);

                if (caps != null &&
                        caps.hasTransport(
                                NetworkCapabilities.TRANSPORT_VPN)) {
                    return true;
                }
            }
        } catch (Exception ignored) {
        }

        return false;
    }

    private void checkPings() {
        if (servers.isEmpty()) {
            Toast.makeText(this,
                    "Ilki Pool yukle veya CSV import et",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (isVpnActive()) {
            Toast.makeText(this,
                    "Ilki VPN-i öçür!",
                    Toast.LENGTH_LONG).show();
            return;
        }

        status.setText("TCP ping barlanýar...");

        AtomicInteger completed = new AtomicInteger(0);
        int total = servers.size();

        ExecutorService executor =
                Executors.newFixedThreadPool(15);

        for (VpnServer server : servers) {
            executor.execute(() -> {
                long ping = -1;

                String protocol = server.protocol == null
                        ? "" : server.protocol.toLowerCase();

                if (!protocol.contains("udp") && server.port > 0) {
                    try {
                        long start = System.nanoTime();

                        Socket socket = new Socket();

                        socket.connect(
                                new InetSocketAddress(
                                        server.ip, server.port),
                                2500);

                        ping = (System.nanoTime() - start)
                                / 1000000;

                        socket.close();

                    } catch (Exception ignored) {
                        ping = -1;
                    }
                }

                server.ping = ping;

                int count = completed.incrementAndGet();

                runOnUiThread(() -> {
                    adapter.notifyDataSetChanged();

                    status.setText(
                            "TCP barlag: " + count + " / " + total);
                });

                if (count == total) {
                    runOnUiThread(() -> {
                        adapter.sortByPing();

                        status.setText(
                                "TCP barlag tamamlandy: " + total);

                        Toast.makeText(this,
                                "Ping barlag tamamlandy",
                                Toast.LENGTH_SHORT).show();
                    });

                    executor.shutdown();
                }
            });
        }
    }

    private void downloadCsv() {
        try {
            String url =
                    "https://www.vpngate.net/api/iphone/";

            DownloadManager.Request request =
                    new DownloadManager.Request(Uri.parse(url));

            request.setTitle("VPN Gate CSV");
            request.setDescription("Downloading server list...");

            request.setNotificationVisibility(
                    DownloadManager.Request
                            .VISIBILITY_VISIBLE_NOTIFY_COMPLETED);

            request.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    "vpngate.csv");

            DownloadManager manager =
                    (DownloadManager) getSystemService(
                            DOWNLOAD_SERVICE);

            manager.enqueue(request);

            status.setText("CSV downloading...");

            Toast.makeText(this,
                    "CSV Downloads papkasyna yuklener",
                    Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            status.setText("Download error: " + e.getMessage());
        }
    }

    private void chooseCsvFile() {
        Intent intent =
                new Intent(Intent.ACTION_OPEN_DOCUMENT);

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");

        startActivityForResult(intent, PICK_CSV_FILE);
    }

    @Override
    protected void onActivityResult(int requestCode,
                                    int resultCode,
                                    Intent data) {
        super.onActivityResult(
                requestCode, resultCode, data);

        if (requestCode == PICK_CSV_FILE &&
                resultCode == RESULT_OK && data != null) {

            Uri uri = data.getData();

            if (uri != null) importCsv(uri);
        }
    }

    private void importCsv(Uri uri) {
        status.setText("CSV reading...");

        new Thread(() -> {
            try {
                StringBuilder content = new StringBuilder();

                InputStream input =
                        getContentResolver().openInputStream(uri);

                if (input == null) {
                    throw new Exception("File cannot be opened");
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

                    poolInfo.setText("CSV IMPORTED: " + result.size());

                    status.setText(result.size() > 0
                            ? "Imported: " + result.size() + " servers"
                            : "No servers found in CSV");
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        status.setText(
                                "Import error: " + e.getMessage()));
            }
        }).start();
    }

    private void loadServers() {
        status.setText("Loading official servers...");

        new Thread(() -> {
            try {
                String data = VpnGateApi.downloadServers();

                List<VpnServer> result =
                        VpnGateParser.parse(data);

                runOnUiThread(() -> {
                    servers.clear();
                    servers.addAll(result);

                    adapter.notifyDataSetChanged();

                    poolInfo.setText(
                            "OFFICIAL CSV: " + result.size());

                    status.setText(
                            "Servers: " + result.size());
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        status.setText(
                                "API error: " + e.getMessage()));
            }
        }).start();
    }
}
