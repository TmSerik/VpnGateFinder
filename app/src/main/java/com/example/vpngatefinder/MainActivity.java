
package com.example.vpngatefinder;

import android.app.Activity;
import android.os.Bundle;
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

    private ListView listView;

    private ServerAdapter adapter;
    private List<VpnServer> servers = new ArrayList<>();

    private boolean updatingCountries = false;
    private boolean pingRunning = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildInterface();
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
                                    + " | VPN Gate Pool"
                                    + "\nTäzelenen: "
                                    + new SimpleDateFormat(
                                    "dd.MM.yyyy HH:mm:ss",
                                    Locale.getDefault())
                                    .format(new Date()));

                    status.setText(
                            "Sanaw alyndy: " + servers.size());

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
                            "UDP port gözlegi: "
                                    + count + " / "
                                    + udpServers.size());

                    if (count == udpServers.size()) {
                        status.setText(
                                "UDP port gözlegi tamamlandy");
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

        if (pingRunning) {
            status.setText("Ping barlagy eýýäm dowam edýär");
            return;
        }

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

                boolean isUdp =
                        server.protocol != null
                                && server.protocol.toUpperCase(
                                Locale.ROOT).startsWith("UDP");

                if (!isUdp && server.port > 0) {

                    long ping = -1;

                    try {
                        long start =
                                System.currentTimeMillis();

                        Socket socket = new Socket();

                        socket.connect(
                                new InetSocketAddress(
                                        server.ip,
                                        server.port),
                                2500);

                        ping = System.currentTimeMillis() - start;
                        socket.close();

                    } catch (Exception ignored) {
                    }

                    server.setLocalTcpPing(ping);
                }

                int count = completed.incrementAndGet();

                runOnUiThread(() -> {

                    adapter.notifyDataSetChanged();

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
}
