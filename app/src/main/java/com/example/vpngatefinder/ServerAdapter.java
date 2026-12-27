
package com.example.vpngatefinder;

import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class ServerAdapter extends BaseAdapter {

    private Context context;

    // Asyl sanaw
    private List<VpnServer> allServers;

    // Ekranda görkezilýän sanaw
    private List<VpnServer> visibleServers;

    private String countryFilter = "";
    private String protocolFilter = "ALL";
    private String searchQuery = "";
    private String sortMode = "NONE";

    public ServerAdapter(Context context, List<VpnServer> servers) {
        this.context = context;
        this.allServers = new ArrayList<>(servers);
        this.visibleServers = new ArrayList<>(servers);
    }

    // Täze sanawy kabul etmek
    public void setServers(List<VpnServer> servers) {
        allServers.clear();
        allServers.addAll(servers);
        applyFilters();
    }

    // Ýurt boýunça filtr
    public void filterCountry(String country) {
        countryFilter = country == null ? "" : country.trim();
        applyFilters();
    }

    // TCP / UDP filtr
    public void filterProtocol(String protocol) {
        protocolFilter = protocol == null
                ? "ALL" : protocol.toUpperCase(Locale.ROOT);
        applyFilters();
    }

    // IP, port, ýurt we hostname gözlegi
    public void search(String query) {
        searchQuery = query == null ? "" : query.trim();
        applyFilters();
    }

    // Ähli filtrleri aýyrmak
    public void clearFilters() {
        countryFilter = "";
        protocolFilter = "ALL";
        searchQuery = "";
        sortMode = "NONE";
        applyFilters();
    }

    // Ýurt boýunça A-Z
    public void sortByCountry() {
        sortMode = "COUNTRY";
        applyFilters();
    }

    // Ýurt kody boýunça
    public void sortByCountryCode() {
        sortMode = "CODE";
        applyFilters();
    }

    // Ping boýunça
    public void sortByPing() {
        sortMode = "PING";
        applyFilters();
    }

    // Tizlik boýunça
    public void sortBySpeed() {
        sortMode = "SPEED";
        applyFilters();
    }

    private void applyFilters() {
        visibleServers.clear();

        for (VpnServer server : allServers) {

            String country = server.country == null
                    ? "" : server.country;

            String code = server.countryCode == null
                    ? "" : server.countryCode;

            String protocol = server.protocol == null
                    ? "" : server.protocol.toUpperCase(Locale.ROOT);

            String ip = server.ip == null ? "" : server.ip;
            String hostname = server.hostname == null
                    ? "" : server.hostname;

            String port = String.valueOf(server.port);

            // Ýurt filtr
            if (!countryFilter.isEmpty()) {
                if (!country.toLowerCase(Locale.ROOT)
                        .contains(countryFilter.toLowerCase(Locale.ROOT))
                        && !code.toLowerCase(Locale.ROOT)
                        .contains(countryFilter.toLowerCase(Locale.ROOT))) {
                    continue;
                }
            }

            // TCP / UDP filtr
            if (!protocolFilter.equals("ALL")) {
                if (!protocol.contains(protocolFilter)) {
                    continue;
                }
            }

            // Gözleg
            if (!searchQuery.isEmpty()) {
                String q = searchQuery.toLowerCase(Locale.ROOT);

                boolean found =
                        country.toLowerCase(Locale.ROOT).contains(q)
                        || code.toLowerCase(Locale.ROOT).contains(q)
                        || ip.toLowerCase(Locale.ROOT).contains(q)
                        || hostname.toLowerCase(Locale.ROOT).contains(q)
                        || port.contains(q)
                        || protocol.toLowerCase(Locale.ROOT).contains(q);

                if (!found) continue;
            }

            visibleServers.add(server);
        }

        // Sort
        if (sortMode.equals("COUNTRY")) {
            Collections.sort(visibleServers,
                    (a, b) -> safe(a.country).compareToIgnoreCase(
                            safe(b.country)));

        } else if (sortMode.equals("CODE")) {
            Collections.sort(visibleServers,
                    (a, b) -> safe(a.countryCode).compareToIgnoreCase(
                            safe(b.countryCode)));

        } else if (sortMode.equals("PING")) {
            Collections.sort(visibleServers, (a, b) -> {
                long pingA = a.ping >= 0 ? a.ping : a.sourcePing;
                long pingB = b.ping >= 0 ? b.ping : b.sourcePing;

                if (pingA < 0 && pingB < 0) return 0;
                if (pingA < 0) return 1;
                if (pingB < 0) return -1;

                return Long.compare(pingA, pingB);
            });

        } else if (sortMode.equals("SPEED")) {
            Collections.sort(visibleServers,
                    (a, b) -> Long.compare(b.speed, a.speed));
        }

        notifyDataSetChanged();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    @Override
    public int getCount() {
        return visibleServers.size();
    }

    @Override
    public Object getItem(int position) {
        return visibleServers.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView,
                        ViewGroup parent) {

        VpnServer server = visibleServers.get(position);

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 16, 20, 16);
        layout.setBackgroundColor(Color.rgb(35, 35, 48));

        TextView country = new TextView(context);
        country.setText(
                safe(server.country) + " (" +
                safe(server.countryCode) + ")");

        country.setTextColor(Color.WHITE);
        country.setTextSize(18);

        TextView details = new TextView(context);

        String portText = server.port > 0
                ? String.valueOf(server.port) : "Unknown";

        String protocol = safe(server.protocol).toUpperCase(
                Locale.ROOT);

        String localPing = server.localTcpPing >= 0
                ? server.localTcpPing + " ms"
                : "Not measured";

        String sourcePing = server.sourcePing >= 0
                ? server.sourcePing + " ms"
                : "Unknown";

        String vpnStatus = safe(server.vpnStatus);

        String speedText = server.speed > 0
                ? String.format(Locale.US, "%.2f Mbps",
                        server.speed / 1000000.0)
                : "Unknown";

        details.setText(
                "IP: " + safe(server.ip) +
                "\nPort: " + portText +
                "\nProtocol: " + protocol +
                "\nLocal TCP Ping: " +
                (protocol.equals("UDP") ? "N/A (UDP)" : localPing) +
                "\nSource Ping: " + sourcePing +
                "\nSpeed: " + speedText +
                "\nVPN Status: " + vpnStatus
        );

        details.setTextColor(Color.LTGRAY);
        details.setTextSize(14);

        layout.addView(country);
        layout.addView(details);

        return layout;
    }
}
