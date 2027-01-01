
package com.example.vpngatefinder;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.content.res.ColorStateList;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.widget.*;
import android.text.Editable;
import android.text.TextWatcher;

import java.net.InetSocketAddress;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class MainActivity extends Activity {

    private final int BG = Color.rgb(20, 20, 30);
    private final int PANEL = Color.rgb(42, 42, 56);
    private final int CYAN = Color.rgb(0, 220, 255);
    private final int WHITE = Color.WHITE;

    private LinearLayout root;
    private TextView status;
    private TextView info;
    private EditText searchBox;

    private Spinner countrySpinner;
    private Spinner protocolSpinner;
    private Spinner statusSpinner;
    private Spinner sortSpinner;

    private ListView listView;

    private ServerAdapter adapter;
    private List<VpnServer> servers = new ArrayList<>();

    private boolean updatingCountries = false;
    private boolean pingRunning = false;

    // Aýratyn serwer pingi
    private Handler detailHandler = new Handler(Looper.getMainLooper());
    private ExecutorService detailExecutor;
    private boolean detailScreenOpen = false;
    private boolean detailCheckRunning = false;
    private VpnServer selectedServer;

    private TextView detailPing;
    private TextView detailHistory;
    private TextView detailStatus;
    private View detailGraph;

    private final List<Long> pingValues = new ArrayList<>();
    private final List<String> pingHistory = new ArrayList<>();
    private SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        preferences = getSharedPreferences("vpn_gate_finder", MODE_PRIVATE);
        installCrashLogger();
        buildInterface();
        root.post(() -> showPreviousCrashIfAny());
    }

    private void buildInterface() {

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(10, 5, 10, 5);
        root.setBackgroundColor(BG);

        TextView title = new TextView(this);
        title.setText("VPN GATE FINDER");
        title.setTextColor(CYAN);
        title.setTextSize(23);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, 1);
        title.setPadding(5, 8, 5, 8);
        root.addView(title);

        info = new TextView(this);
        info.setText("VPN Gate Finder");
        info.setTextColor(WHITE);
        info.setTextSize(12);
        info.setPadding(5, 2, 5, 5);
        root.addView(info);

        TextView favoriteHelp = new TextView(this);
        favoriteHelp.setText("Halanýanlara goşmak: serweriň üstünde uzak bas. Aýyrmak üçin ýene uzak bas.");
        favoriteHelp.setTextColor(Color.rgb(255, 210, 80));
        favoriteHelp.setTextSize(11);
        favoriteHelp.setPadding(8, 5, 8, 7);
        favoriteHelp.setBackgroundColor(PANEL);
        root.addView(favoriteHelp);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);

        Button loadButton = makeButton("SANAWY AL");
        loadButton.setOnClickListener(v -> loadPoolServers());

        Button pingButton = makeButton("PING BARLA");
        pingButton.setOnClickListener(v -> checkPings());

        Button clearButton = makeButton("ARASSALA");
        clearButton.setOnClickListener(v -> clearAllFilters());

        buttons.addView(loadButton,
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        buttons.addView(pingButton,
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        buttons.addView(clearButton,
                new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        root.addView(buttons);

        LinearLayout extraButtons = new LinearLayout(this);
        extraButtons.setOrientation(LinearLayout.HORIZONTAL);
        Button compareButton = makeButton("DEŇEŞDIR");
        compareButton.setOnClickListener(v -> showCompareDialog());
        Button speedButton = makeButton("TIZLIK TESTI");
        speedButton.setOnClickListener(v -> runSpeedTest());
        Button monitorButton = makeButton("MONITOR");
        monitorButton.setOnClickListener(v -> toggleMonitor(monitorButton));
        Button crashButton = makeButton("CRASH LOG");
        crashButton.setOnClickListener(v -> showCrashLog());
        extraButtons.addView(compareButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        extraButtons.addView(speedButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        extraButtons.addView(monitorButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        extraButtons.addView(crashButton, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(extraButtons);

        searchBox = new EditText(this);
        searchBox.setSingleLine(true);
        searchBox.setTextSize(14);
        searchBox.setHint("IP, ýurt ýa-da hostname gözle...");
        searchBox.setHintTextColor(Color.GRAY);
        searchBox.setTextColor(WHITE);
        searchBox.setPadding(10, 4, 10, 4);
        searchBox.setBackgroundTintList(
                ColorStateList.valueOf(CYAN));

        root.addView(searchBox,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout filters = new LinearLayout(this);
        filters.setOrientation(LinearLayout.HORIZONTAL);

        countrySpinner = new Spinner(this);
        protocolSpinner = new Spinner(this);
        statusSpinner = new Spinner(this);
        sortSpinner = new Spinner(this);

        addSpinner(filters, countrySpinner);
        addSpinner(filters, protocolSpinner);
        addSpinner(filters, statusSpinner);
        addSpinner(filters, sortSpinner);

        root.addView(filters);

        setSpinnerItems(protocolSpinner, new String[]{
                "ALL", "TCP", "UDP"
        });

        setSpinnerItems(statusSpinner, new String[]{
                "ALL STATUS", "VERIFIED", "FAILED", "UNKNOWN"
        });

        setSpinnerItems(sortSpinner, new String[]{
                "DEFAULT", "COUNTRY A-Z",
                "COUNTRY CODE", "LOW PING", "HIGH SPEED"
        });

        adapter = new ServerAdapter(this, servers);

        listView = new ListView(this);
        listView.setBackgroundColor(BG);
        listView.setDivider(
                new android.graphics.drawable.ColorDrawable(
                        Color.rgb(65, 65, 80)));
        listView.setDividerHeight(1);
        listView.setAdapter(adapter);

        listView.setOnItemLongClickListener((parent, view, position, id) -> { VpnServer s=adapter.getItem(position); s.isFavorite=!s.isFavorite; preferences.edit().putBoolean("fav_"+s.ip+"_"+s.port+"_"+s.protocol,s.isFavorite).apply(); adapter.notifyDataSetChanged(); Toast.makeText(this,s.isFavorite?"Halanýanlara goşuldy ★":"Halanýanlardan aýryldy",Toast.LENGTH_SHORT).show(); return true; });

        // Serwere basylanda aýratyn maglumat sahypasyny aç
        listView.setOnItemClickListener((parent, view, position, id) -> {
            VpnServer server = adapter.getItem(position);

            if (server.protocol == null
                    || !server.protocol.toUpperCase(Locale.ROOT)
                    .startsWith("TCP")) {

                Toast.makeText(this,
                        "Häzirlikçe diňe TCP serwerler barlanýar",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (server.port <= 0) {
                Toast.makeText(this,
                        "Serweriň porty näbelli",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            openServerDetails(server);
        });

        root.addView(listView,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0, 1));

        status = new TextView(this);
        status.setText("Taýýar");
        status.setTextColor(CYAN);
        status.setTextSize(12);
        status.setPadding(5, 5, 5, 5);
        root.addView(status);

        setContentView(root);

        setupFilters();
        updateCountrySpinner();
    }

    // Programma garaşylmadyk Java ýalňyşlygy bilen ýapylsa, sebäbini ýazga al.
    private File getCrashLogFile() {
        return new File(getFilesDir(), "vpn_gate_finder_crash.txt");
    }

    private void installCrashLogger() {
        final Thread.UncaughtExceptionHandler previous =
                Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try (PrintWriter writer = new PrintWriter(
                    new FileWriter(getCrashLogFile(), false))) {
                writer.println("VPN Gate Finder crash log");
                writer.println("Time: " + new Date());
                writer.println("Thread: " + thread.getName());
                error.printStackTrace(writer);
                writer.flush();
            } catch (Exception ignored) {
            }
            if (previous != null) previous.uncaughtException(thread, error);
        });
    }

    private String readCrashLog() {
        File file = getCrashLogFile();
        if (!file.exists()) return "";
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                result.append(line).append("\\n");
                if (result.length() > 18000) {
                    result.append("... log truncated ...");
                    break;
                }
            }
        } catch (IOException e) {
            return "Log faýly okalmady: " + e.getMessage();
        }
        return result.toString();
    }

    private void showPreviousCrashIfAny() {
        String log = readCrashLog();
        if (log.isEmpty()) return;
        new android.app.AlertDialog.Builder(this)
                .setTitle("Öňki ýapylmanyň Crash Log-y")
                .setMessage("Öňki gezek programma ýapylanda ýalňyşlyk ýazga alyndy. CRASH LOG düwmesinden hem görüp bilersiň.")
                .setPositiveButton("GÖRKEZ", (dialog, which) -> showCrashLog())
                .setNegativeButton("ÝAP", null)
                .show();
    }

    private void showCrashLog() {
        String log = readCrashLog();
        if (log.isEmpty()) log = "Entäk crash log ýok.\n\nBellik: Android programmany ýalňyşlyk döretmän zor bilen ýapsa, bu usul sebäbini ýazga alyp bilmez.";
        final String content = log;
        ScrollView scroll = new ScrollView(this);
        TextView text = new TextView(this);
        text.setText(content);
        text.setTextColor(WHITE);
        text.setTextSize(12);
        text.setPadding(12, 12, 12, 12);
        scroll.addView(text);
        new android.app.AlertDialog.Builder(this)
                .setTitle("CRASH LOG")
                .setView(scroll)
                .setPositiveButton("ÝAP", null)
                .setNeutralButton("LOG-Y ARASSALA", (dialog, which) -> {
                    File file = getCrashLogFile();
                    if (file.exists()) file.delete();
                    Toast.makeText(this, "Crash log arassalandy", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private List<VpnServer> favorites() {
        List<VpnServer> out = new ArrayList<>();
        for (VpnServer s : servers) if (s.isFavorite) out.add(s);
        return out;
    }

    private void showCompareDialog() {
        List<VpnServer> fav = favorites();
        if (fav.size() < 2) {
            Toast.makeText(this, "Deňeşdirmek üçin azyndan 2 serweri ⭐ halanýanlara goş", Toast.LENGTH_LONG).show();
            return;
        }
        String[] labels = new String[fav.size()];
        boolean[] checked = new boolean[fav.size()];
        for (int i = 0; i < fav.size(); i++) {
            VpnServer server = fav.get(i);
            labels[i] = server.country + " | " + server.ip + ":" + server.port;
        }
        new android.app.AlertDialog.Builder(this)
            .setTitle("2 ýa-da 3 serwer saýla")
            .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> {
                if (isChecked) {
                    int count = 0;
                    for (boolean value : checked) if (value) count++;
                    if (count > 3) {
                        checked[which] = false;
                        ((android.app.AlertDialog) dialog).getListView().setItemChecked(which, false);
                        Toast.makeText(this, "Iň köp 3 serwer saýlap bolýar", Toast.LENGTH_SHORT).show();
                    }
                }
            })
            .setNegativeButton("Yza", null)
            .setPositiveButton("DEŇEŞDIR", (dialog, which) -> {
                List<VpnServer> selected = new ArrayList<>();
                for (int i = 0; i < checked.length; i++) if (checked[i]) selected.add(fav.get(i));
                if (selected.size() < 2 || selected.size() > 3) {
                    Toast.makeText(this, "Takyk 2 ýa-da 3 serwer saýla", Toast.LENGTH_LONG).show();
                    return;
                }
                showComparisonCards(selected);
            }).show();
    }

    private void showComparisonCards(List<VpnServer> selected) {
        long bestPing = Long.MAX_VALUE;
        for (VpnServer server : selected) {
            if (server.localPingChecked && server.localTcpPing >= 0) bestPing = Math.min(bestPing, server.localTcpPing);
        }
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(12, 8, 12, 8);
        content.setBackgroundColor(BG);
        TextView intro = new TextView(this);
        intro.setText("Saýlanan serwerleriň görkezijileri");
        intro.setTextColor(CYAN);
        intro.setTextSize(14);
        intro.setPadding(4, 4, 4, 10);
        content.addView(intro);
        for (int i = 0; i < selected.size(); i++) {
            VpnServer server = selected.get(i);
            boolean best = server.localPingChecked && server.localTcpPing >= 0 && server.localTcpPing == bestPing;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(14, 12, 14, 12);
            card.setBackgroundColor(PANEL);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = 10;
            content.addView(card, params);
            TextView heading = new TextView(this);
            heading.setText((i + 1) + ". " + server.country + (best ? "   ★ IŇ PES PING" : ""));
            heading.setTextColor(best ? Color.rgb(100, 255, 140) : CYAN);
            heading.setTextSize(16);
            heading.setTypeface(null, 1);
            card.addView(heading);
            TextView address = new TextView(this);
            address.setText(server.ip + ":" + server.port + " • " + server.protocol);
            address.setTextColor(WHITE);
            address.setTextSize(12);
            address.setPadding(0, 5, 0, 8);
            card.addView(address);
            String ping = !server.localPingChecked ? "Entek barlanmady" : (server.localTcpPing < 0 ? "Elýeterli däl" : server.localTcpPing + " ms");
            addCompareRow(card, "TCP ping", ping, best);
            addCompareRow(card, "Çeşme tizligi", String.format(Locale.US, "%.2f Mbps", server.speed / 1000000.0), false);
            addCompareRow(card, "VPN ýagdaýy", server.vpnStatus == null ? "Näbelli" : server.vpnStatus, false);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        new android.app.AlertDialog.Builder(this).setTitle("SERWER DEŇEŞDIRMESI").setView(scroll).setPositiveButton("ÝAP", null).show();
    }

    private void addCompareRow(LinearLayout card, String label, String value, boolean highlight) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 3, 0, 3);
        TextView left = new TextView(this);
        left.setText(label);
        left.setTextColor(Color.LTGRAY);
        left.setTextSize(12);
        row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView right = new TextView(this);
        right.setText(value);
        right.setTextColor(highlight ? Color.rgb(100, 255, 140) : WHITE);
        right.setTextSize(12);
        right.setTypeface(null, 1);
        right.setGravity(Gravity.RIGHT);
        row.addView(right);
        card.addView(row);
    }
    private boolean monitorRunning = false;
    private Handler monitorHandler = new Handler(Looper.getMainLooper());
    private ExecutorService monitorExecutor;
    private final Runnable monitorRunnable = () -> { if (monitorRunning) monitorFavorites(); };

    private void toggleMonitor(Button button) {
        if (monitorRunning) {
            monitorRunning = false;
            monitorHandler.removeCallbacks(monitorRunnable);
            if (monitorExecutor != null) monitorExecutor.shutdownNow();
            monitorExecutor = null;
            button.setText("MONITOR");
            status.setText("Awtomatik gözegçilik duruzyldy");
            return;
        }
        if (favorites().isEmpty()) {
            Toast.makeText(this, "Ilki TCP serwerleri ⭐ halanýanlara goş", Toast.LENGTH_LONG).show();
            return;
        }
        monitorRunning = true;
        monitorExecutor = Executors.newSingleThreadExecutor();
        button.setText("MONITOR: ON");
        monitorFavorites();
    }

    private void monitorFavorites() {
        if (!monitorRunning || monitorExecutor == null || monitorExecutor.isShutdown()) return;
        List<VpnServer> fav = favorites();
        monitorExecutor.execute(() -> {
            int done = 0;
            for (VpnServer s : fav) {
                if (!monitorRunning) break;
                if (s.protocol == null || !s.protocol.toUpperCase(Locale.ROOT).startsWith("TCP") || s.port <= 0) continue;
                long value = -1;
                try {
                    long start = System.currentTimeMillis();
                    Socket socket = new Socket();
                    try { socket.connect(new InetSocketAddress(s.ip, s.port), 1800); value = System.currentTimeMillis() - start; }
                    finally { socket.close(); }
                } catch (Exception ignored) { }
                s.setLocalTcpPing(value);
                done++;
            }
            final int checked = done;
            runOnUiThread(() -> {
                if (!monitorRunning) return;
                adapter.notifyDataSetChanged();
                status.setText("Monitor: " + checked + " serwer barlandy. Indiki barlag 30 sekuntdan soň.");
                monitorHandler.postDelayed(monitorRunnable, 30000);
            });
        });
    }

    private void runSpeedTest() {
        if (pingRunning || detailScreenOpen) {
            Toast.makeText(this, "Ilki ping barlagyny tamamla", Toast.LENGTH_SHORT).show();
            return;
        }
        status.setText("Internet download we upload tizligi ölçenýär...");
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            double downloadMbps = -1;
            double uploadMbps = -1;
            String downloadError = null;
            String uploadError = null;

            try {
                java.net.HttpURLConnection connection = (java.net.HttpURLConnection)
                    new java.net.URL("https://speed.cloudflare.com/__down?bytes=5000000").openConnection();
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(20000);
                long bytes = 0;
                byte[] buffer = new byte[8192];
                long start = System.nanoTime();
                try (java.io.InputStream input = connection.getInputStream()) {
                    int n;
                    while ((n = input.read(buffer)) != -1) bytes += n;
                } finally { connection.disconnect(); }
                double seconds = Math.max(0.001, (System.nanoTime() - start) / 1000000000.0);
                downloadMbps = bytes * 8.0 / seconds / 1000000.0;
            } catch (Exception e) { downloadError = e.getMessage(); }

            try {
                byte[] data = new byte[2000000];
                new java.util.Random().nextBytes(data);
                java.net.HttpURLConnection connection = (java.net.HttpURLConnection)
                    new java.net.URL("https://speed.cloudflare.com/__up").openConnection();
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(20000);
                connection.setFixedLengthStreamingMode(data.length);
                connection.setRequestProperty("Content-Type", "application/octet-stream");
                long start = System.nanoTime();
                try (java.io.OutputStream output = connection.getOutputStream()) {
                    output.write(data);
                    output.flush();
                }
                int response = connection.getResponseCode();
                if (response >= 200 && response < 300) {
                    try (java.io.InputStream input = connection.getInputStream()) {
                        byte[] discard = new byte[1024];
                        while (input.read(discard) != -1) { }
                    }
                    double seconds = Math.max(0.001, (System.nanoTime() - start) / 1000000000.0);
                    uploadMbps = data.length * 8.0 / seconds / 1000000.0;
                } else {
                    uploadError = "HTTP " + response;
                }
                connection.disconnect();
            } catch (Exception e) { uploadError = e.getMessage(); }

            final double down = downloadMbps;
            final double up = uploadMbps;
            final String downProblem = downloadError;
            final String upProblem = uploadError;
            runOnUiThread(() -> {
                String downText = down < 0 ? "Download: ölçelmedi (" + downProblem + ")"
                    : String.format(Locale.US, "Download: %.2f Mbps", down);
                String upText = up < 0 ? "Upload: ölçelmedi (" + upProblem + ")"
                    : String.format(Locale.US, "Upload: %.2f Mbps", up);
                String message = downText + "\\n" + upText;
                status.setText("Tizlik testi tamamlandy");
                new android.app.AlertDialog.Builder(this).setTitle("INTERNET TIZLIGI")
                    .setMessage(message).setPositiveButton("Ýap", null).show();
            });
            executor.shutdown();
        });
    }

    private void addSpinner(
            LinearLayout parent, Spinner spinner) {

        parent.addView(spinner,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1));
    }

    private Button makeButton(String text) {

        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(WHITE);
        button.setTextSize(11);
        button.setAllCaps(false);
        button.setPadding(2, 2, 2, 2);
        button.setBackgroundTintList(
                ColorStateList.valueOf(PANEL));

        return button;
    }

    private void setSpinnerItems(
            Spinner spinner, String[] values) {

        ArrayAdapter<String> a =
                new ArrayAdapter<String>(
                        this,
                        android.R.layout.simple_spinner_item,
                        values) {

                    @Override
                    public View getView(
                            int position,
                            View convertView,
                            ViewGroup parent) {

                        TextView text = (TextView)
                                super.getView(
                                        position,
                                        convertView,
                                        parent);

                        text.setTextColor(WHITE);
                        text.setTextSize(11);
                        return text;
                    }

                    @Override
                    public View getDropDownView(
                            int position,
                            View convertView,
                            ViewGroup parent) {

                        TextView text = (TextView)
                                super.getDropDownView(
                                        position,
                                        convertView,
                                        parent);

                        text.setTextColor(WHITE);
                        text.setBackgroundColor(PANEL);
                        text.setTextSize(13);
                        text.setPadding(12, 12, 12, 12);
                        return text;
                    }
                };

        a.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spinner.setAdapter(a);
        spinner.setBackgroundTintList(
                ColorStateList.valueOf(CYAN));
    }

    private void setupFilters() {

        countrySpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        if (updatingCountries) return;

                        String value =
                                parent.getItemAtPosition(position)
                                        .toString();

                        adapter.filterCountry(
                                position == 0 ? "" : value);
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                });

        protocolSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        adapter.filterProtocol(
                                position == 0 ? "" :
                                        position == 1 ? "TCP" : "UDP");
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                });

        statusSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        String[] values = {
                                "", "verified", "failed", "unknown"
                        };

                        adapter.filterVpnStatus(values[position]);
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                });

        sortSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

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
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                });

        searchBox.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start,
                    int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start,
                    int before, int count) {

                adapter.search(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void updateCountrySpinner() {

        Set<String> countrySet = new HashSet<>();
        countrySet.add("ALL COUNTRIES");

        for (VpnServer server : servers) {
            if (server.country != null
                    && !server.country.trim().isEmpty()) {
                countrySet.add(server.country);
            }
        }

        List<String> countries = new ArrayList<>();
        countries.add("ALL COUNTRIES");

        for (String country : countrySet) {
            if (!country.equals("ALL COUNTRIES")) {
                countries.add(country);
            }
        }

        java.util.Collections.sort(
                countries.subList(1, countries.size()),
                String.CASE_INSENSITIVE_ORDER);

        updatingCountries = true;

        ArrayAdapter<String> a =
                new ArrayAdapter<String>(
                        this,
                        android.R.layout.simple_spinner_item,
                        countries) {

                    @Override
                    public View getView(
                            int position,
                            View convertView,
                            ViewGroup parent) {

                        TextView t = (TextView)
                                super.getView(
                                        position,
                                        convertView,
                                        parent);

                        t.setTextColor(WHITE);
                        t.setTextSize(11);
                        return t;
                    }

                    @Override
                    public View getDropDownView(
                            int position,
                            View convertView,
                            ViewGroup parent) {

                        TextView t = (TextView)
                                super.getDropDownView(
                                        position,
                                        convertView,
                                        parent);

                        t.setTextColor(WHITE);
                        t.setBackgroundColor(PANEL);
                        return t;
                    }
                };

        a.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        countrySpinner.setAdapter(a);
        countrySpinner.setSelection(0);

        countrySpinner.post(() ->
                updatingCountries = false);
    }

    private void clearAllFilters() {

        searchBox.setText("");

        updatingCountries = true;
        countrySpinner.setSelection(0);
        countrySpinner.post(() ->
                updatingCountries = false);

        protocolSpinner.setSelection(0);
        statusSpinner.setSelection(0);
        sortSpinner.setSelection(0);

        adapter.clearFilters();
        status.setText("Filtrler arassalandy");
    }

    private void loadPoolServers() {

        if (pingRunning) {
            status.setText("Ilki ping barlagynyň tamamlanmagyna garaş");
            return;
        }

        if (detailScreenOpen) {
            status.setText("Ilki serwer maglumat sahypasyny ýap");
            return;
        }

        status.setText("VPN Gate sanawy ýüklenýär...");

        ExecutorService executor =
                Executors.newSingleThreadExecutor();

        executor.execute(() -> {

            try {
                // Esasy sanaw Pool JSON-den, goşmaça serwerler resmi CSV-den alynýar.
                String poolData = VpnGateApi.downloadPoolServers();
                List<VpnServer> result = VpnGateParser.parsePool(poolData);

                int csvAdded = 0;
                try {
                    String csvData = VpnGateApi.downloadServers();
                    List<VpnServer> csvServers = VpnGateParser.parse(csvData);
                    csvAdded = mergeCsvServers(result, csvServers);
                } catch (Exception csvError) {
                    android.util.Log.w("VPNGateFinder",
                            "Official CSV source unavailable; Pool list kept", csvError);
                }
                final int addedFromCsv = csvAdded;

                runOnUiThread(() -> {

                    servers = result;
                    for (VpnServer s : servers) s.isFavorite=preferences.getBoolean("fav_"+s.ip+"_"+s.port+"_"+s.protocol,false);
                    adapter.setServers(servers);

                    updateCountrySpinner();

                    info.setText(
                            "Serwer sany: " + servers.size()
                                    + " | Pool JSON + Official CSV"
                                    + "\nTäzelenen: "
                                    + new SimpleDateFormat(
                                    "dd.MM.yyyy HH:mm:ss",
                                    Locale.getDefault())
                                    .format(new Date()));

                    status.setText(
                            "Sanaw alyndy: " + servers.size() + " | CSV goşmaça: " + addedFromCsv);

                    enrichUdpPorts(servers);
                });

            } catch (Exception e) {

                runOnUiThread(() ->
                        status.setText(
                                "Ýalňyşlyk: " + e.getMessage()));

            } finally {
                executor.shutdown();
            }
        });
    }

    // JSON we resmi CSV sanawlaryny IP boýunça birleşdirýär, gaýtalanmalary goşmaýar.
    private int mergeCsvServers(List<VpnServer> pool, List<VpnServer> csv) {
        Map<String, VpnServer> byIp = new HashMap<>();
        Set<String> keys = new HashSet<>();
        for (VpnServer server : pool) {
            byIp.put(server.ip, server);
            keys.add(server.ip + ":" + server.port + ":" + server.protocol);
        }
        int added = 0;
        for (VpnServer fromCsv : csv) {
            VpnServer existing = byIp.get(fromCsv.ip);
            if (existing != null) {
                if (existing.port <= 0 && fromCsv.port > 0) existing.port = fromCsv.port;
                if ((existing.protocol == null || existing.protocol.isEmpty())
                        && fromCsv.protocol != null) existing.protocol = fromCsv.protocol;
                if ((existing.hostname == null || existing.hostname.isEmpty())
                        && fromCsv.hostname != null) existing.hostname = fromCsv.hostname;
                continue;
            }
            String key = fromCsv.ip + ":" + fromCsv.port + ":" + fromCsv.protocol;
            if (keys.add(key)) {
                pool.add(fromCsv);
                byIp.put(fromCsv.ip, fromCsv);
                added++;
            }
        }
        return added;
    }
    private void enrichUdpPorts(List<VpnServer> list) {

        // Käbir çeşme ýazgylarynda probe_targets porty boş bolup biler.
        // TCP we UDP üçin porty OpenVPN config faýlyndan ätiýaçlyk usulda al.
        List<VpnServer> missingPortServers = new ArrayList<>();

        for (VpnServer server : list) {
            if (server.port <= 0 && server.configPath != null
                    && !server.configPath.trim().isEmpty()) {
                missingPortServers.add(server);
            }
        }

        if (missingPortServers.isEmpty()) {
            status.setText("Port maglumatlary taýýar");
            return;
        }

        AtomicInteger completed = new AtomicInteger(0);
        ExecutorService executor = Executors.newFixedThreadPool(8);

        for (VpnServer server : missingPortServers) {
            executor.execute(() -> {
                try {
                    String configJson = VpnGateApi.downloadConfig(server.configPath);
                    int port = VpnGateParser.parseConfigPort(configJson);
                    String protocol = VpnGateParser.parseConfigProtocol(configJson);

                    if (port > 0) server.port = port;

                    if (protocol != null) {
                        String p = protocol.toUpperCase(Locale.ROOT);
                        if (p.startsWith("UDP")) server.protocol = "UDP";
                        else if (p.startsWith("TCP")) server.protocol = "TCP";
                    }
                } catch (Exception e) {
                    android.util.Log.w("VPNGateFinder",
                            "Port config yuklenmedi: " + server.ip, e);
                }

                int count = completed.incrementAndGet();
                runOnUiThread(() -> {
                    adapter.notifyDataSetChanged();
                    status.setText("Port dikeldilýär: " + count + " / "
                            + missingPortServers.size());
                    if (count == missingPortServers.size()) {
                        status.setText("Port maglumatlary barlandy");
                    }
                });
            });
        }

        executor.shutdown();
    }
    // Umumy sanawdaky serwerleriň pingini barlamak
    private void checkPings() {

        if (servers.isEmpty()) {
            status.setText("Ilki serwer sanawyny al");
            return;
        }

        if (pingRunning) {
            status.setText("Ping barlagy eýýäm dowam edýär");
            return;
        }

        if (detailScreenOpen) {
            status.setText("Ilki aýratyn ping sahypasyny ýap");
            return;
        }

        // Ping barlagy wagtynda netijeleri janly tertiple.
        adapter.sortByPing();

        final List<VpnServer> checkingServers =
                adapter.getVisibleServers();

        if (checkingServers.isEmpty()) {
            status.setText("Barlamak üçin serwer ýok");
            return;
        }

        pingRunning = true;

        status.setText(
                "Ýerli TCP ping barlanýar: "
                        + checkingServers.size() + " serwer");

        AtomicInteger completed = new AtomicInteger(0);

        ExecutorService executor =
                Executors.newFixedThreadPool(15);

        for (VpnServer server : checkingServers) {

            executor.execute(() -> {

                boolean isTcp =
                        server.protocol != null
                                && server.protocol.toUpperCase(
                                Locale.ROOT).startsWith("TCP");

                if (isTcp && server.port > 0) {

                    long ping = -1;

                    try {
                        long start =
                                System.currentTimeMillis();

                        Socket socket = new Socket();

                        try {
                            socket.connect(
                                    new InetSocketAddress(
                                            server.ip,
                                            server.port),
                                    2500);

                            ping = System.currentTimeMillis() - start;

                        } finally {
                            socket.close();
                        }

                    } catch (Exception ignored) {
                    }

                    server.setLocalTcpPing(ping);
                }

                int count = completed.incrementAndGet();

                runOnUiThread(() -> {

                    // UI-ni agyrlaşdyrmazlyk üçin sanawy ilkinji jogapdan soň
                    // we her 20 netijeden bir gezek täzeden tertiple.
                    if (count == 1 || count % 20 == 0
                            || count == checkingServers.size()) {
                        adapter.sortByPing();
                    }

                    status.setText(
                            "Ping barlagy: "
                                    + count + " / "
                                    + checkingServers.size());

                    if (count == checkingServers.size()) {

                        adapter.sortByPing();

                        pingRunning = false;

                        status.setText(
                                "Tamamlandy! "
                                        + checkingServers.size()
                                        + " serwer barlandy. "
                                        + "Iň pes ping ýokarda.");
                    }
                });
            });
        }

        executor.shutdown();
    }

    // Aýratyn serwer maglumat sahypasy
    private void openServerDetails(VpnServer server) {

        if (pingRunning) {
            Toast.makeText(this,
                    "Ilki umumy ping barlagyny tamamla",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        stopDetailPing();

        selectedServer = server;
        detailScreenOpen = true;
        pingHistory.clear();
        pingValues.clear();

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(20, 15, 20, 15);
        page.setBackgroundColor(BG);

        TextView title = new TextView(this);
        title.setText("SERVER DETAILS");
        title.setTextColor(CYAN);
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, 1);
        title.setPadding(5, 15, 5, 20);
        page.addView(title);

        TextView country = makeDetailText(
                safe(server.country) + " (" +
                        safe(server.countryCode) + ")",
                20, WHITE, true);
        page.addView(country);

        page.addView(makeDetailText(
                "IP: " + safe(server.ip),
                16, CYAN, true));

        page.addView(makeDetailText(
                "Hostname: " + safe(server.hostname),
                14, WHITE, false));

        page.addView(makeDetailText(
                "Port: " + server.port,
                15, WHITE, false));

        page.addView(makeDetailText(
                "Protocol: " + safe(server.protocol),
                15, WHITE, false));

        page.addView(makeDetailText(
                String.format(Locale.US,
                        "Speed: %.2f Mbps",
                        server.speed / 1000000.0),
                15, Color.GREEN, false));

        page.addView(makeDetailText(
                "Source Ping: " +
                        (server.sourcePing >= 0
                                ? server.sourcePing + " ms"
                                : "Unknown"),
                14, Color.LTGRAY, false));

        TextView pingTitle = makeDetailText(
                "CURRENT TCP PING",
                16, CYAN, true);
        pingTitle.setPadding(0, 25, 0, 5);
        page.addView(pingTitle);

        detailPing = new TextView(this);
        detailPing.setText("Barlanýar...");
        detailPing.setTextColor(Color.YELLOW);
        detailPing.setTextSize(38);
        detailPing.setGravity(Gravity.CENTER);
        detailPing.setTypeface(null, 1);
        detailPing.setPadding(5, 15, 5, 15);
        page.addView(detailPing);

        detailStatus = makeDetailText(
                "Ping barlagy başlaýar...",
                13, CYAN, false);
        page.addView(detailStatus);

        TextView graphTitle = makeDetailText(
                "PING GRAPH (LAST 20 CHECKS)",
                16, CYAN, true);
        graphTitle.setPadding(0, 16, 0, 5);
        page.addView(graphTitle);

        detailGraph = createPingGraph();
        int graphHeight = (int) (150 * getResources().getDisplayMetrics().density);
        page.addView(detailGraph, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, graphHeight));

        TextView historyTitle = makeDetailText(
                "PING HISTORY",
                16, CYAN, true);
        historyTitle.setPadding(0, 20, 0, 5);
        page.addView(historyTitle);

        detailHistory = makeDetailText(
                "Netijeler garaşylýar...",
                14, WHITE, false);
        page.addView(detailHistory);

        View spacer = new View(this);
        page.addView(spacer,
                new LinearLayout.LayoutParams(
                        1, 0, 1));

        Button stopButton = makeButton("STOP PING");
        stopButton.setTextSize(15);
        stopButton.setBackgroundTintList(
                ColorStateList.valueOf(
                        Color.rgb(150, 35, 35)));

        stopButton.setOnClickListener(v -> {
            stopDetailPing();
            detailStatus.setText("Ping barlagy duruzyldy");
            detailPing.setText("STOP");
            detailPing.setTextColor(Color.GRAY);
        });

        page.addView(stopButton,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));

        Button backButton = makeButton("YZA");
        backButton.setTextSize(15);
        backButton.setOnClickListener(v -> returnToList());

        page.addView(backButton,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(page);

        startDetailPing();
    }

    private View createPingGraph() {

        return new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);

                float left = 12 * getResources().getDisplayMetrics().density;
                float right = getWidth() - left;
                float top = 12 * getResources().getDisplayMetrics().density;
                float bottom = getHeight() - top;

                paint.setColor(Color.rgb(65, 65, 80));
                paint.setStrokeWidth(1.5f);
                for (int i = 0; i <= 4; i++) {
                    float y = top + (bottom - top) * i / 4f;
                    canvas.drawLine(left, y, right, y, paint);
                }

                List<Long> values = new ArrayList<>(pingValues);
                if (values.isEmpty()) {
                    paint.setColor(Color.LTGRAY);
                    paint.setTextSize(13 * getResources().getDisplayMetrics().density);
                    canvas.drawText("Waiting for ping results...", left + 8, (top + bottom) / 2, paint);
                    return;
                }

                long max = 100;
                for (Long value : values) {
                    if (value != null && value > max) max = value;
                }
                max = Math.max(100, ((max + 49) / 50) * 50);

                float step = values.size() > 1
                        ? (right - left) / (values.size() - 1) : 0;
                float previousX = 0;
                float previousY = 0;
                boolean hasPrevious = false;

                for (int i = 0; i < values.size(); i++) {
                    Long value = values.get(i);
                    float x = values.size() > 1 ? left + step * i : (left + right) / 2;

                    if (value == null || value < 0) {
                        paint.setColor(Color.RED);
                        paint.setStyle(Paint.Style.FILL);
                        canvas.drawCircle(x, bottom - 5, 4 * getResources().getDisplayMetrics().density, paint);
                        hasPrevious = false;
                        continue;
                    }

                    float y = bottom - ((float) value / max) * (bottom - top);
                    paint.setColor(value < 100 ? Color.GREEN : value < 250 ? Color.YELLOW : Color.RED);
                    paint.setStrokeWidth(2.5f);
                    paint.setStyle(Paint.Style.STROKE);
                    if (hasPrevious) canvas.drawLine(previousX, previousY, x, y, paint);
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(x, y, 4 * getResources().getDisplayMetrics().density, paint);
                    previousX = x;
                    previousY = y;
                    hasPrevious = true;
                }

                paint.setColor(Color.LTGRAY);
                paint.setTextSize(10 * getResources().getDisplayMetrics().density);
                canvas.drawText("0 ms", left, getHeight() - 1, paint);
                canvas.drawText(max + " ms", left, top - 2, paint);
            }
        };
    }

    private TextView makeDetailText(
            String value, int size, int color, boolean bold) {

        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setPadding(3, 5, 3, 5);

        if (bold) {
            text.setTypeface(null, 1);
        }

        return text;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    // Her gezek öňki barlag gutarandan soň täzeden barlaýar
    private void startDetailPing() {

        if (!detailScreenOpen || selectedServer == null) {
            return;
        }

        if (detailExecutor != null
                && !detailExecutor.isShutdown()) {
            detailExecutor.shutdownNow();
        }

        detailExecutor =
                Executors.newSingleThreadExecutor();

        detailStatus.setText("TCP ping barlagy dowam edýär...");

        runDetailPing();
    }

    private void runDetailPing() {

        if (!detailScreenOpen
                || selectedServer == null
                || detailExecutor == null
                || detailExecutor.isShutdown()
                || detailCheckRunning) {
            return;
        }

        detailCheckRunning = true;

        final VpnServer server = selectedServer;

        detailExecutor.execute(() -> {

            long ping = -1;

            try {
                long start = System.currentTimeMillis();

                Socket socket = new Socket();

                try {
                    socket.connect(
                            new InetSocketAddress(
                                    server.ip,
                                    server.port),
                            2000);

                    ping = System.currentTimeMillis() - start;

                } finally {
                    socket.close();
                }

            } catch (Exception ignored) {
            }

            final long result = ping;

            runOnUiThread(() -> {

                detailCheckRunning = false;

                if (!detailScreenOpen
                        || selectedServer != server
                        || detailPing == null) {
                    return;
                }

                String time = new SimpleDateFormat(
                        "HH:mm:ss",
                        Locale.getDefault()).format(new Date());

                if (result >= 0) {

                    server.setLocalTcpPing(result);

                    detailPing.setText(result + " ms");
                    detailPing.setTextColor(
                            result < 100 ? Color.GREEN :
                                    result < 250 ? Color.YELLOW :
                                            Color.RED);

                    detailStatus.setText(
                            "Soňky barlag: " + time
                                    + " | TCP jogap berdi");

                    pingHistory.add(time + "  " + result + " ms");
                    pingValues.add(result);

                } else {

                    server.setLocalTcpPing(-1);

                    detailPing.setText("FAILED");
                    detailPing.setTextColor(Color.RED);

                    detailStatus.setText(
                            "Soňky barlag: " + time
                                    + " | Jogap gelmedi");

                    pingHistory.add(time + "  FAILED");
                    pingValues.add(-1L);
                }

                while (pingHistory.size() > 10) {
                    pingHistory.remove(0);
                }
                while (pingValues.size() > 20) {
                    pingValues.remove(0);
                }
                if (detailGraph != null) detailGraph.invalidate();

                StringBuilder history = new StringBuilder();

                for (int i = pingHistory.size() - 1;
                     i >= 0; i--) {

                    history.append(pingHistory.get(i))
                            .append("\n");
                }

                detailHistory.setText(history.toString());

                adapter.notifyDataSetChanged();

                // Indiki barlag 2 sekuntdan soň
                if (detailScreenOpen
                        && detailExecutor != null
                        && !detailExecutor.isShutdown()) {

                    detailHandler.postDelayed(
                            () -> runDetailPing(), 2000);
                }
            });
        });
    }

    private void stopDetailPing() {

        detailHandler.removeCallbacksAndMessages(null);

        if (detailExecutor != null) {
            detailExecutor.shutdownNow();
            detailExecutor = null;
        }

        detailCheckRunning = false;
    }

    private void returnToList() {

        stopDetailPing();

        detailScreenOpen = false;
        selectedServer = null;

        detailPing = null;
        detailHistory = null;
        detailStatus = null;
        detailGraph = null;

        setContentView(root);

        adapter.notifyDataSetChanged();
    }

    @Override
    public void onBackPressed() {

        if (detailScreenOpen) {
            returnToList();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        stopDetailPing();
        monitorRunning = false;
        monitorHandler.removeCallbacksAndMessages(null);
        if (monitorExecutor != null) {
            monitorExecutor.shutdownNow();
            monitorExecutor = null;
        }
        super.onDestroy();
    }
}
