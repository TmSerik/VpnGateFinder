
package com.example.vpngatefinder;

import android.app.Activity;
import android.app.DownloadManager;
import android.os.Bundle;
import android.os.Environment;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import android.text.Editable;
import android.text.TextWatcher;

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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class MainActivity extends Activity {

    private static final int PICK_CSV_FILE = 1001;

    private final int BG = Color.rgb(20, 20, 30);
    private final int PANEL = Color.rgb(42, 42, 56);
    private final int WHITE = Color.WHITE;

    private List<VpnServer> servers = new ArrayList<>();
    private ServerAdapter adapter;

    private TextView status;
    private TextView poolInfo;

    private Spinner countrySpinner;
    private Spinner protocolSpinner;
    private Spinner statusSpinner;
    private Spinner sortSpinner;

    private EditText searchBox;
    private boolean updatingCountries = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(12, 12, 12, 12);
        layout.setBackgroundColor(BG);

        TextView title = new TextView(this);
        title.setText("VPN GATE FINDER");
        title.setTextSize(24);
        title.setTextColor(WHITE);
        title.setTypeface(null, Typeface.BOLD);

        poolInfo = new TextView(this);
        poolInfo.setText("POOL: Not loaded");
        poolInfo.setTextColor(Color.CYAN);
        poolInfo.setPadding(0, 8, 0, 8);
        poolInfo.setTextSize(12);

        status = new TextView(this);
        status.setText("Ready");
        status.setTextColor(Color.GREEN);
        status.setPadding(0, 6, 0, 8);

        Button poolButton = makeButton("LOAD / REFRESH SERVER POOL");
        poolButton.setOnClickListener(v -> loadPoolServers());

        searchBox = new EditText(this);
        searchBox.setSingleLine(true);
        searchBox.setTextColor(WHITE);
        searchBox.setHintTextColor(Color.LTGRAY);
        searchBox.setHint("Search IP, country, port, hostname...");
        searchBox.setBackgroundTintList(
                ColorStateList.valueOf(Color.CYAN));

        searchBox.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                adapter.search(s.toString());
                updateCount();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        countrySpinner = new Spinner(this);
        protocolSpinner = new Spinner(this);
        statusSpinner = new Spinner(this);
        sortSpinner = new Spinner(this);

        styleSpinner(countrySpinner);
        styleSpinner(protocolSpinner);
        styleSpinner(statusSpinner);
        styleSpinner(sortSpinner);

        setupSpinner(protocolSpinner,
                new String[]{"ALL PROTOCOLS", "TCP", "UDP"});

        setupSpinner(statusSpinner,
                new String[]{"ALL STATUS", "VERIFIED", "FAILED", "UNKNOWN"});

        setupSpinner(sortSpinner,
                new String[]{
                        "DEFAULT ORDER",
                        "COUNTRY A-Z",
                        "COUNTRY CODE",
                        "LOWEST PING",
                        "HIGHEST SPEED"
                });

        countrySpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(
                    AdapterView<?> parent, View view,
                    int position, long id) {

                if (updatingCountries) return;

                String selected =
                        parent.getItemAtPosition(position).toString();

                adapter.filterCountry(
                        position == 0 ? "" : selected);

                updateCount();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        protocolSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(
                    AdapterView<?> parent, View view,
                    int position, long id) {

                String selected =
                        parent.getItemAtPosition(position).toString();

                adapter.filterProtocol(
                        position == 0 ? "" : selected);

                updateCount();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        statusSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(
                    AdapterView<?> parent, View view,
                    int position, long id) {

                String selected =
                        parent.getItemAtPosition(position).toString();

                adapter.filterVpnStatus(
                        position == 0 ? "" : selected.toLowerCase(Locale.ROOT));

                updateCount();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        sortSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(
                    AdapterView<?> parent, View view,
                    int position, long id) {

                switch (position) {
                    case 0:
                        adapter.sortByDefault();
                        break;
                    case 1:
                        adapter.sortByCountry();
                        break;
                    case 2:
                        adapter.sortByCountryCode();
                        break;
                    case 3:
                        adapter.sortByPing();
                        break;
                    case 4:
                        adapter.sortBySpeed();
                        break;
                }

                updateCount();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        Button resetButton = makeButton("CLEAR ALL FILTERS");
        resetButton.setOnClickListener(v -> clearAllFilters());

        Button pingButton = makeButton("PING BARLA");
        pingButton.setOnClickListener(v -> checkPings());

        Button downloadButton = makeButton("DOWNLOAD CSV");
        downloadButton.setOnClickListener(v -> downloadCsv());

        Button importButton = makeButton("IMPORT CSV FILE");
        importButton.setOnClickListener(v -> chooseCsvFile());

        Button refresh = makeButton("REFRESH OFFICIAL CSV");
        refresh.setOnClickListener(v -> loadServers());

        ListView list = new ListView(this);
        list.setBackgroundColor(BG);
        adapter = new ServerAdapter(this, servers);
        list.setAdapter(adapter);

        layout.addView(title);
        layout.addView(poolInfo);
        layout.addView(status);
        layout.addView(poolButton);
        layout.addView(searchBox);
        layout.addView(countrySpinner);
        layout.addView(protocolSpinner);
        layout.addView(statusSpinner);
        layout.addView(sortSpinner);
        layout.addView(resetButton);
        layout.addView(pingButton);
        layout.addView(downloadButton);
        layout.addView(importButton);
        layout.addView(refresh);

        layout.addView(list, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(layout);
        updateCountrySpinner();
    }

    private Button makeButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(WHITE);
        button.setBackgroundTintList(
                ColorStateList.valueOf(PANEL));
        return button;
    }

    private void styleSpinner(Spinner spinner) {
        spinner.setBackgroundTintList(
                ColorStateList.valueOf(Color.CYAN));
    }

    private void setupSpinner(Spinner spinner, String[] items) {
        DarkSpinnerAdapter spinnerAdapter =
                new DarkSpinnerAdapter(items);

        spinner.setAdapter(spinnerAdapter);
    }

    private class DarkSpinnerAdapter
            extends ArrayAdapter<String> {

        DarkSpinnerAdapter(String[] items) {
            super(MainActivity.this,
                    android.R.layout.simple_spinner_item,
                    items);

            setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item);
        }

        @Override
        public View getView(
                int position, View convertView, ViewGroup parent) {

            TextView text = createTextView();
            text.setText(getItem(position));
            return text;
        }

        @Override
        public View getDropDownView(
                int position, View convertView, ViewGroup parent) {

            TextView text = createTextView();
            text.setText(getItem(position));
            text.setBackgroundColor(PANEL);
            text.setPadding(20, 18, 20, 18);
            return text;
        }

        private TextView createTextView() {
            TextView text = new TextView(MainActivity.this);
            text.setTextColor(WHITE);
            text.setTextSize(14);
            text.setPadding(12, 14, 12, 14);
            text.setBackgroundColor(BG);
            return text;
        }
    }

    private void updateCountrySpinner() {
        Set<String> uniqueCountries = new HashSet<>();

        for (VpnServer server : servers) {
            if (server.country != null &&
                    !server.country.trim().isEmpty()) {
                uniqueCountries.add(server.country.trim());
            }
        }

        List<String> countries = new ArrayList<>();
        countries.add("ALL COUNTRIES");

        List<String> sorted = new ArrayList<>(uniqueCountries);
        java.util.Collections.sort(
                sorted, String.CASE_INSENSITIVE_ORDER);

        countries.addAll(sorted);

        updatingCountries = true;

        countrySpinner.setAdapter(
                new DarkSpinnerAdapter(
                        countries.toArray(new String[0])));

        countrySpinner.setSelection(0);
        updatingCountries = false;
    }

    private void updateCount() {
        status.setText(
                "Showing " + adapter.getCount() +
                " / " + servers.size() + " servers");
    }

    private void clearAllFilters() {
        searchBox.setText("");
        countrySpinner.setSelection(0);
        protocolSpinner.setSelection(0);
        statusSpinner.setSelection(0);
        sortSpinner.setSelection(0);

        adapter.clearFilters();
        updateCount();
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

                    adapter.setServers(servers);
                    updateCountrySpinner();

                    poolInfo.setText(
                            "POOL SERVERS: " + result.size() +
                            "\nSOURCE UPDATED: " + formatTime(sourceTime) +
                            "\nLOADED ON DEVICE: " + loadedTime);

                    status.setText(
                            result.isEmpty()
                            ? "No servers found!"
                            : "Pool loaded: " + result.size() + " servers");
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    status.setText("Pool error: " + e.getMessage());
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
        } catch (Exception ignored) {}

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

        status.setText("Local TCP ping checking...");

        AtomicInteger completed = new AtomicInteger(0);
        int total = servers.size();

        ExecutorService executor =
                Executors.newFixedThreadPool(15);

        for (VpnServer server : servers) {
            executor.execute(() -> {
                long ping = -1;

                String protocol = server.protocol == null
                        ? "" : server.protocol.toLowerCase(Locale.ROOT);

                if (!protocol.contains("udp") && server.port > 0) {
                    try {
                        long start = System.nanoTime();
                        Socket socket = new Socket();

                        socket.connect(
                                new InetSocketAddress(
                                        server.ip, server.port), 2500);

                        ping = (System.nanoTime() - start) / 1000000;
                        socket.close();

                    } catch (Exception ignored) {
                        ping = -1;
                    }
                }

                server.setLocalTcpPing(ping);

                int count = completed.incrementAndGet();

                runOnUiThread(() -> {
                    adapter.notifyDataSetChanged();
                    status.setText("TCP check: " + count + " / " + total);
                });

                if (count == total) {
                    runOnUiThread(() -> {
                        adapter.sortByPing();
                        status.setText("TCP check completed: " + total);

                        Toast.makeText(this,
                                "Ping check completed",
                                Toast.LENGTH_SHORT).show();
                    });

                    executor.shutdown();
                }
            });
        }
    }

    private void downloadCsv() {
        try {
            String url = "https://www.vpngate.net/api/iphone/";

            DownloadManager.Request request =
                    new DownloadManager.Request(Uri.parse(url));

            request.setTitle("VPN Gate CSV");
            request.setDescription("Downloading server list...");

            request.setNotificationVisibility(
                    DownloadManager.Request
                            .VISIBILITY_VISIBLE_NOTIFY_COMPLETED);

            request.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS, "vpngate.csv");

            DownloadManager manager =
                    (DownloadManager) getSystemService(DOWNLOAD_SERVICE);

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
    protected void onActivityResult(
            int requestCode, int resultCode, Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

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

                    adapter.setServers(servers);
                    updateCountrySpinner();

                    poolInfo.setText("CSV IMPORTED: " + result.size());
                    status.setText(
                            "Imported: " + result.size() + " servers");
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        status.setText("Import error: " + e.getMessage()));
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

                    adapter.setServers(servers);
                    updateCountrySpinner();

                    poolInfo.setText(
                            "OFFICIAL CSV: " + result.size());

                    status.setText("Servers: " + result.size());
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        status.setText("API error: " + e.getMessage()));
            }
        }).start();
    }
}
