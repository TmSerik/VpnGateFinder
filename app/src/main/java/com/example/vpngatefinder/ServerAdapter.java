
package com.example.vpngatefinder;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class ServerAdapter extends BaseAdapter {

    private Context context;
    private List<VpnServer> allServers;
    private List<VpnServer> visibleServers;

    private String countryFilter = "";
    private String protocolFilter = "";
    private String statusFilter = "";
    private String searchQuery = "";
    private String sortMode = "default";

    private final int BG = Color.rgb(28, 28, 40);
    private final int WHITE = Color.WHITE;
    private final int CYAN = Color.CYAN;

    public ServerAdapter(Context context, List<VpnServer> servers) {
        this.context = context;
        this.allServers = new ArrayList<>(servers);
        this.visibleServers = new ArrayList<>(servers);
    }

    public void setServers(List<VpnServer> servers) {
        allServers.clear();
        allServers.addAll(servers);
        applyFilters();
    }

    public void filterCountry(String value) {
        countryFilter = value == null ? "" : value;
        applyFilters();
    }

    public void filterProtocol(String value) {
        protocolFilter = value == null ? "" : value;
        applyFilters();
    }

    public void filterVpnStatus(String value) {
        statusFilter = value == null ? "" : value;
        applyFilters();
    }

    public void search(String value) {
        searchQuery = value == null ? "" : value;
        applyFilters();
    }

    public void clearFilters() {
        countryFilter = "";
        protocolFilter = "";
        statusFilter = "";
        searchQuery = "";
        sortMode = "default";
        applyFilters();
    }

    public void sortByDefault() {
        sortMode = "default";
        applyFilters();
    }

    public void sortByCountry() {
        sortMode = "country";
        applyFilters();
    }

    public void sortByCountryCode() {
        sortMode = "code";
        applyFilters();
    }

    public void sortByPing() {
        sortMode = "ping";
        applyFilters();
    }

    public void sortBySpeed() {
        sortMode = "speed";
        applyFilters();
    }

    // Häzirki ekranda görünýän serwerleriň sanawy
    public List<VpnServer> getVisibleServers() {
        return new ArrayList<>(visibleServers);
    }

    private void applyFilters() {
        visibleServers.clear();

        for (VpnServer server : allServers) {

            String country = server.country == null ? "" : server.country;
            String code = server.countryCode == null ? "" : server.countryCode;
            String protocol = server.protocol == null ? "" : server.protocol;
            String vpnStatus = server.vpnStatus == null
                    ? "unknown" : server.vpnStatus;

            if (!countryFilter.isEmpty()
                    && !country.toLowerCase(Locale.ROOT)
                    .contains(countryFilter.toLowerCase(Locale.ROOT))
                    && !code.equalsIgnoreCase(countryFilter)) {
                continue;
            }

            if (!protocolFilter.isEmpty()
                    && !protocol.equalsIgnoreCase(protocolFilter)) {
                continue;
            }

            if (!statusFilter.isEmpty()
                    && !vpnStatus.equalsIgnoreCase(statusFilter)) {
                continue;
            }

            String query = searchQuery.toLowerCase(Locale.ROOT);

            if (!query.isEmpty()) {
                String data = (
                        country + " " + code + " " +
                        server.ip + " " + server.hostname + " " +
                        server.port + " " + protocol
                ).toLowerCase(Locale.ROOT);

                if (!data.contains(query)) continue;
            }

            visibleServers.add(server);
        }

        if (sortMode.equals("country")) {
            Collections.sort(visibleServers,
                    (a, b) -> safe(a.country).compareToIgnoreCase(safe(b.country)));

        } else if (sortMode.equals("code")) {
            Collections.sort(visibleServers,
                    (a, b) -> safe(a.countryCode).compareToIgnoreCase(safe(b.countryCode)));

        } else if (sortMode.equals("ping")) {
            Collections.sort(visibleServers, (a, b) -> {
                // Ilki TCP jogap berenler, soň FAILED, iň soňunda NOT CHECKED.
                int rankA = !a.localPingChecked ? 2
                        : (a.localTcpPing >= 0 ? 0 : 1);
                int rankB = !b.localPingChecked ? 2
                        : (b.localTcpPing >= 0 ? 0 : 1);
                if (rankA != rankB) return Integer.compare(rankA, rankB);

                if (rankA == 0) {
                    return Long.compare(a.localTcpPing, b.localTcpPing);
                }
                // FAILED we NOT CHECKED toparlarynyň içinde çeşme pingini tertiple.
                long pingA = a.sourcePing;
                long pingB = b.sourcePing;
                if (pingA < 0 && pingB < 0) return 0;
                if (pingA < 0) return 1;
                if (pingB < 0) return -1;
                return Long.compare(pingA, pingB);
            });

        } else if (sortMode.equals("speed")) {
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
    public VpnServer getItem(int position) {
        return visibleServers.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    private TextView makeText(String value, int size, int color,
                              boolean bold) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setPadding(0, 3, 0, 3);

        if (bold) {
            text.setTypeface(null, Typeface.BOLD);
        }

        return text;
    }

    @Override
    public View getView(int position, View convertView,
                        ViewGroup parent) {

        VpnServer server = getItem(position);

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(16, 14, 16, 14);
        layout.setBackgroundColor(BG);

        TextView title = makeText(
                (server.isFavorite ? "★ " : "") + safe(server.country) + " (" +
                safe(server.countryCode) + ")",
                17, server.isFavorite ? Color.YELLOW : WHITE, true);

        TextView ip = makeText(
                "IP: " + safe(server.ip),
                15, CYAN, true);

        TextView connection = makeText(
                "Port: " +
                (server.port > 0 ? server.port : "Unknown") +
                "    Protocol: " + safe(server.protocol),
                14, WHITE, false);

        String localPing;

        if (!server.localPingChecked) {
            localPing = "Not checked";
        } else if (server.localTcpPing < 0) {
            localPing = "Failed";
        } else {
            localPing = server.localTcpPing + " ms";
        }

        TextView ping = makeText(
                "Local TCP Ping: " + localPing,
                14, Color.YELLOW, true);

        TextView source = makeText(
                "Source Ping: " +
                (server.sourcePing >= 0
                        ? server.sourcePing + " ms" : "Unknown"),
                13, Color.LTGRAY, false);

        TextView speed = makeText(
                String.format(Locale.US,
                        "Speed: %.2f Mbps",
                        server.speed / 1000000.0),
                14, Color.GREEN, false);

        String vpnStatus = safe(server.vpnStatus)
                .toUpperCase(Locale.ROOT);

        int statusColor;

        if (vpnStatus.equals("VERIFIED")) {
            statusColor = Color.GREEN;
        } else if (vpnStatus.equals("FAILED")) {
            statusColor = Color.RED;
        } else {
            statusColor = Color.YELLOW;
        }

        TextView vpn = makeText(
                "VPN Status: " + vpnStatus,
                14, statusColor, true);

        layout.addView(title);
        layout.addView(ip);
        layout.addView(connection);
        layout.addView(ping);
        layout.addView(source);
        layout.addView(speed);
        layout.addView(vpn);

        View divider = new View(context);
        divider.setBackgroundColor(Color.DKGRAY);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1);

        params.topMargin = 10;
        layout.addView(divider, params);

        return layout;
    }
}
