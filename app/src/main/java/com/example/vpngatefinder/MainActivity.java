
package com.example.vpngatefinder;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.graphics.Color;
import android.content.res.ColorStateList;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.widget.*;
import android.text.Editable;
import android.text.TextWatcher;

import java.net.InetSocketAddress;
import java.net.Socket;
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

    private ServerAdapter adapter;
    private List<VpnServer> servers = new ArrayList<>();

    private boolean updatingCountries = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        buildInterface();
    }

    private void buildInterface() {

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(12, 12, 12, 12);
        root.setBackgroundColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(this);
        title.setText("VPN GATE FINDER");
        title.setTextColor(CYAN);
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, 1);
        title.setPadding(5, 15, 5, 15);
        content.addView(title);

        info = new TextView(this);
        info.setText("VPN Gate Finder");
        info.setTextColor(WHITE);
        info.setTextSize(13);
        info.setPadding(5, 5, 5, 10);
        content.addView(info);

        Button loadButton = makeButton("VPN GATE SANAWYNY AL");
        loadButton.setOnClickListener(v -> loadPoolServers());
        content.addView(loadButton);

        Button pingButton = makeButton("HAKYKY PING WE TCP BARLA");
        pingButton.setOnClickListener(v -> checkPings());
        content.addView(pingButton);

        Button clearButton = makeButton("ÄHLI FILTRLERI ARASSALA");
        clearButton.setOnClickListener(v -> clearAllFilters());
        content.addView(clearButton);

        searchBox = new EditText(this);
        searchBox.setSingleLine(true);
        searchBox.setHint("IP, ýurt ýa-da hostname gözle...");
        searchBox.setHintTextColor(Color.GRAY);
        searchBox.setTextColor(WHITE);
        searchBox.setTextSize(14);
        searchBox.setPadding(12, 8, 12, 8);
        searchBox.setBackgroundTintList(
                ColorStateList.valueOf(CYAN));

        content.addView(searchBox);

        countrySpinner = new Spinner(this);
        protocolSpinner = new Spinner(this);
        statusSpinner = new Spinner(this);
        sortSpinner = new Spinner(this);

        addLabel(content, "ÝURT BOÝUNÇA FILTR");
        content.addView(countrySpinner);

        addLabel(content, "PROTOKOL");
        content.addView(protocolSpinner);

        addLabel(content, "VPN STATUS");
        content.addView(statusSpinner);

        addLabel(content, "SORTLAMA");
        content.addView(sortSpinner);

        String[] protocols = {
                "ALL PROTOCOLS",
                "TCP",
                "UDP"
        };

        String[] statuses = {
                "ALL STATUS",
                "VERIFIED",
                "FAILED",
                "UNKNOWN"
        };

        String[] sorts = {
                "DEFAULT ORDER",
                "COUNTRY A-Z",
                "COUNTRY CODE",
                "LOWEST PING",
                "HIGHEST SPEED"
        };

        setSpinnerItems(protocolSpinner, protocols);
        setSpinnerItems(statusSpinner, statuses);
        setSpinnerItems(sortSpinner, sorts);

        adapter = new ServerAdapter(this, servers);
        ListView listView = new ListView(this);
        listView.setBackgroundColor(BG);
        listView.setDivider(
                new android.graphics.drawable.ColorDrawable(
                        Color.rgb(65, 65, 80)));
        listView.setDividerHeight(1);
        listView.setAdapter(adapter);

        LinearLayout.LayoutParams listParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);

        content.addView(listView, listParams);

        status = new TextView(this);
        status.setText("Taýýar");
        status.setTextColor(CYAN);
        status.setTextSize(13);
        status.setPadding(5, 10, 5, 10);
        content.addView(status);

        scroll.addView(content);

        root.addView(scroll,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0, 1));

        setContentView(root);

        setupFilters();
        updateCountrySpinner();
    }

    private void addLabel(LinearLayout parent, String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(CYAN);
        label.setTextSize(12);
        label.setPadding(5, 10, 5, 3);
        parent.addView(label);
    }

    private Button makeButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(WHITE);
        button.setTextSize(13);
        button.setAllCaps(false);
        button.setBackgroundTintList(
                ColorStateList.valueOf(PANEL));
        return button;
    }

    private void setSpinnerItems(
            Spinner spinner, String[] values) {

        ArrayAdapter<String> a = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_item,
                values) {

            @Override
            public View getView(
                    int position, View convertView,
                    ViewGroup parent) {

                TextView text = (TextView) super.getView(
                        position, convertView, parent);

                text.setTextColor(WHITE);
                text.setTextSize(13);
                text.setPadding(8, 8, 8, 8);
                return text;
            }

            @Override
            public View getDropDownView(
                    int position, View convertView,
                    ViewGroup parent) {

                TextView text = (TextView) super.getDropDownView(
                        position, convertView, parent);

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
                            View view, int position, long id) {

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
                            View view, int position, long id) {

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
                            View view, int position, long id) {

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
                            View view, int position, long id) {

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

        ArrayAdapter<String> a = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_item,
                countries) {

            @Override
            public View getView(
                    int position, View convertView,
                    ViewGroup parent) {

                TextView t = (TextView) super.getView(
                        position, convertView, parent);
                t.setTextColor(WHITE);
                return t;
            }

            @Override
            public View getDropDownView(
                    int position, View convertView,
                    ViewGroup parent) {

                TextView t = (TextView) super.getDropDownView(
                        position, convertView, parent);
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

        status.setText("VPN Gate sanawy ýüklenýär...");

        ExecutorService executor =
                Executors.newSingleThreadExecutor();

        executor.execute(() -> {
            try {
                String data =
                        VpnGateApi.downloadPoolServers();

                List<VpnServer> result =
                        VpnGateParser.parsePool(data);

                runOnUiThread(() -> {
                    servers = result;
                    adapter.setServers(servers);
                    updateCountrySpinner();

                    info.setText(
                            "Serwer sany: " + servers.size()
                                    + "\nÇeşme: VPN Gate Pool"
                                    + "\nTäzelenen: "
                                    + new SimpleDateFormat(
                                    "dd.MM.yyyy HH:mm:ss",
                                    Locale.getDefault())
                                    .format(new Date()));

                    status.setText(
                            "Sanaw alyndy: " + servers.size()
                                    + " serwer");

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

    private void enrichUdpPorts(List<VpnServer> list) {

        List<VpnServer> udpServers = new ArrayList<>();

        for (VpnServer server : list) {
            if (server.protocol != null
                    && server.protocol.toLowerCase(Locale.ROOT)
                    .startsWith("udp")
                    && server.port <= 0
                    && server.configPath != null
                    && !server.configPath.isEmpty()) {

                udpServers.add(server);
            }
        }

        if (udpServers.isEmpty()) {
            status.setText("UDP port gözlegi gerek däl");
            return;
        }

        AtomicInteger completed = new AtomicInteger(0);

        ExecutorService executor =
                Executors.newFixedThreadPool(8);

        for (VpnServer server : udpServers) {

            executor.execute(() -> {

                try {
                    String configJson =
                            VpnGateApi.downloadConfig(
                                    server.configPath);

                    int port =
                            VpnGateParser.parseConfigPort(
                                    configJson);

                    String protocol =
                            VpnGateParser.parseConfigProtocol(
                                    configJson);

                    if (port > 0) {
                        server.port = port;
                    }

                    if (protocol != null) {
                        String p = protocol.toUpperCase(
                                Locale.ROOT);

                        if (p.startsWith("UDP")) {
                            server.protocol = "UDP";
                        } else if (p.startsWith("TCP")) {
                            server.protocol = "TCP";
                        }
                    }

                } catch (Exception ignored) {
                }

                int count = completed.incrementAndGet();

                runOnUiThread(() -> {
                    adapter.notifyDataSetChanged();

                    status.setText(
                            "UDP port gözlenýär: "
                                    + count + " / "
                                    + udpServers.size());

                    if (count == udpServers.size()) {
                        status.setText(
                                "UDP port gözlegi tamamlandy: "
                                        + count + " / "
                                        + udpServers.size());
                    }
                });
            });
        }

        executor.shutdown();
    }

    private void checkPings() {

        if (servers.isEmpty()) {
            status.setText("Ilki serwer sanawyny al");
            return;
        }

        status.setText("Ýerli TCP ping barlanýar...");

        AtomicInteger completed = new AtomicInteger(0);

        ExecutorService executor =
                Executors.newFixedThreadPool(15);

        for (VpnServer server : servers) {

            executor.execute(() -> {

                if (server.protocol != null
                        && server.protocol.toUpperCase(
                        Locale.ROOT).startsWith("UDP")) {

                    int count = completed.incrementAndGet();

                    runOnUiThread(() -> {
                        status.setText(
                                "TCP barlag: " + count
                                        + " / " + servers.size());
                    });

                    return;
                }

                long ping = -1;

                try {
                    long start = System.currentTimeMillis();

                    Socket socket = new Socket();
                    socket.connect(
                            new InetSocketAddress(
                                    server.ip, server.port),
                            2500);

                    ping = System.currentTimeMillis() - start;
                    socket.close();

                } catch (Exception ignored) {
                }

                server.setLocalTcpPing(ping);

                int count = completed.incrementAndGet();

                runOnUiThread(() -> {
                    adapter.notifyDataSetChanged();

                    status.setText(
                            "TCP barlag: " + count
                                    + " / " + servers.size());

                    if (count == servers.size()) {
                        status.setText(
                                "TCP ping barlagy tamamlandy");
                    }
                });
            });
        }

        executor.shutdown();
    }
}
