
package com.example.vpngatefinder;

import android.util.Base64;
import java.nio.charset.StandardCharsets;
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

            if (line.isEmpty() || line.startsWith("*")
                    || line.startsWith("#")) {
                continue;
            }

            try {
                String[] p = splitCsv(line);

                if (p.length < 15) continue;

                if (p[0].equalsIgnoreCase("HostName")) continue;

                String hostname = p[0].trim();
                String ip = p[1].trim();
                String country = p[5].trim();
                String countryCode = p[6].trim();

                long speed = parseNumber(p[4]);
                long ping = parseNumber(p[3]);

                if (ip.isEmpty()) continue;

                int port = 443;
                String protocol = "TCP";

                String config = p[14].trim();

                try {
                    byte[] decoded = Base64.decode(
                            config, Base64.DEFAULT);
                    String ovpn = new String(
                            decoded, StandardCharsets.UTF_8);

                    for (String configLine : ovpn.split("\\r?\\n")) {
                        String s = configLine.trim();

                        if (s.startsWith("remote ")) {
                            String[] parts = s.split("\\s+");
                            if (parts.length >= 3) {
                                port = Integer.parseInt(parts[2]);
                            }
                        }

                        if (s.startsWith("proto ")) {
                            String[] parts = s.split("\\s+");
                            if (parts.length >= 2) {
                                protocol = parts[1]
                                        .toUpperCase()
                                        .startsWith("UDP")
                                        ? "UDP" : "TCP";
                            }
                        }
                    }
                } catch (Exception ignored) {
                    // Config tapylmasa, default TCP/443 galýar.
                }

                servers.add(new VpnServer(
                        country,
                        countryCode,
                        ip,
                        port,
                        protocol,
                        ping,
                        speed,
                        hostname
                ));

            } catch (Exception e) {
                android.util.Log.e(
                        "VpnGateParser",
                        "CSV setiri okalmady", e);
            }
        }

        return servers;
    }

    private static long parseNumber(String value) {
        try {
            return Long.parseLong(value.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private static String[] splitCsv(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (c == '"') {
                if (quoted && i + 1 < line.length()
                        && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (c == ',' && !quoted) {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }

        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }
}
