
package com.example.vpngatefinder;

import java.util.ArrayList;
import java.util.List;

public class VpnGateParser {

    public static List<VpnServer> parse(String data) {
        List<VpnServer> servers = new ArrayList<>();

        if (data == null || data.trim().isEmpty()) {
            return servers;
        }

        String[] lines = data.replace("\uFEFF", "").split("\\r?\\n");

        for (String line : lines) {
            line = line.trim();

            // API başlygyny we boş setirleri geç
            if (line.isEmpty() || line.startsWith("*")
                    || line.startsWith("#")) {
                continue;
            }

            try {
                String[] parts = parseCsvLine(line);

                if (parts.length < 15) {
                    continue;
                }

                String hostname = parts[0].trim();
                String ip = parts[1].trim();
                String country = parts[5].trim();
                String countryCode = parts[6].trim();

                long score = Long.parseLong(parts[2].trim());
                long ping = Long.parseLong(parts[3].trim());

                if (ip.isEmpty() || hostname.isEmpty()) {
                    continue;
                }

                VpnServer server = new VpnServer(
                    country,
                    countryCode,
                    ip,
                    443,
                    "TCP",
                    ping,
                    score,
                    hostname
                );

                servers.add(server);

            } catch (Exception e) {
                android.util.Log.e(
                    "VpnGateParser",
                    "CSV setiri işlenmedi: " + line,
                    e
                );
            }
        }

        android.util.Log.d(
            "VpnGateParser",
            "Tapylan serwer sany: " + servers.size()
        );

        return servers;
    }

    private static String[] parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean quoted = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (c == '"') {
                if (quoted && i + 1 < line.length()
                        && line.charAt(i + 1) == '"') {
                    value.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (c == ',' && !quoted) {
                fields.add(value.toString());
                value.setLength(0);
            } else {
                value.append(c);
            }
        }

        fields.add(value.toString());
        return fields.toArray(new String[0]);
    }
}
