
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
    private List<VpnServer> allServers;
    private List<VpnServer> visibleServers;

    private String countryFilter = "";
    private String protocolFilter = "";
    private String statusFilter = "";
    private String searchQuery = "";
    private String sortMode = "default";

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

    private void applyFilters() {
        visibleServers.clear();

        for (VpnServer server : allServers) {

            if (!countryFilter.isEmpty()
                    && !server.country.toLowerCase(Locale.ROOT)
                    .contains(countryFilter.toLowerCase(Locale.ROOT))
                    && !server.countryCode.equalsIgnoreCase(countryFilter)) {
                continue;
            }

            if (!protocolFilter.isEmpty()
                    && !server.protocol.equalsIgnoreCase(protocolFilter)) {
                continue;
            }

            if (!statusFilter.isEmpty()
                    && !server.vpnStatus.equalsIgnoreCase(statusFilter)) {
                continue;
            }

            String query = searchQuery.toLowerCase(Locale.ROOT);

            if (!query.isEmpty()) {
                String data = (
                        server.country + " " +
                        server.countryCode + " " +
                        server.ip + " " +
                        server.hostname + " " +
                        server.port + " " +
                        server.protocol
                ).toLowerCase(Locale.ROOT);

                if (!data.contains(query)) {
                    continue;
                }
            }

            visibleServers.add(server);
        }

        if (sortMode.equals("country")) {
            Collections.sort(visibleServers,
                    (a, b) -> a.country.compareToIgnoreCase(b.country));

        } else if (sortMode.equals("code")) {
            Collections.sort(visibleServers,
                    (a, b) -> a.countryCode.compareToIgnoreCase(b.countryCode));

        } else if (sortMode.equals("ping")) {
            Collections.sort(visibleServers, (a, b) -> {
                long pingA = a.localPingChecked
                        ? a.localTcpPing : a.sourcePing;
                long pingB = b.localPingChecked
                        ? b.localTcpPing : b.sourcePing;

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

    @Override
    public View getView(int position, View convertView,
                        ViewGroup parent) {

        VpnServer server = getItem(position);

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 14, 20, 14);
        layout.setBackgroundColor(Color.rgb(245, 247, 250));

        TextView title = new TextView(context);
        title.setText(server.country + " (" + server.countryCode + ")");
        title.setTextColor(Color.BLACK);
        title.setTextSize(17);
        title.setTypeface(null, 1);

        TextView details = new TextView(context);
        details.setText(
                "IP: " + server.ip +
                "\nPort: " + (server.port > 0 ? server.port : "Unknown") +
                "\nProtocol: " + server.protocol +
                "\nLocal TCP Ping: " +
                (server.localPingChecked
                        ? (server.localTcpPing >= 0
                        ? server.localTcpPing + " ms" : "Failed")
                        : "Not checked") +
                "\nSource Ping: " +
                (server.sourcePing >= 0
                        ? server.sourcePing + " ms" : "Unknown") +
                "\nSpeed: " +
                String.format(Locale.US, "%.2f Mbps",
                        server.speed / 1000000.0) +
                "\nVPN Status: " + server.vpnStatus.toUpperCase(Locale.ROOT)
        );

        details.setTextColor(Color.DKGRAY);
        details.setTextSize(14);

        layout.addView(title);
        layout.addView(details);

        return layout;
    }
}
