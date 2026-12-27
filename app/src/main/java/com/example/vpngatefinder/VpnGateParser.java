
package com.example.vpngatefinder;

import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
                }

                servers.add(new VpnServer(
                        country, countryCode, ip, port,
                        protocol, ping, speed, hostname
                ));

            } catch (Exception e) {
                android.util.Log.e(
                        "VpnGateParser", "CSV error", e);
            }
        }

        return servers;
    }

    public static List<VpnServer> parsePool(String data) {
        List<VpnServer> servers = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        if (data == null || data.trim().isEmpty()) {
            return servers;
        }

        try {
            JSONObject root = new JSONObject(data);
            JSONArray array = root.optJSONArray("servers");

            if (array == null) return servers;

            for (int i = 0; i < array.length(); i++) {
                try {
                    JSONObject item = array.getJSONObject(i);

                    String ip = item.optString("ip", "").trim();
                    if (ip.isEmpty() || !seen.add(ip)) continue;

                    String hostname =
                            item.optString("hostname", "");

                    String country =
                            item.optString("country_name", "Unknown");

                    String countryCode =
                            item.optString("country_code", "");

                    long ping = item.optLong("ping_ms", -1);
                    long speed = item.optLong("speed_bps", 0);

                    String protocol = "TCP";
                    int port = 0;

                    JSONObject vpnProbe =
                            item.optJSONObject("vpn_probe");

                    if (vpnProbe != null) {
                        String p = vpnProbe.optString(
                                "protocol", "").toUpperCase();

                        if (p.contains("UDP")) {
                            protocol = "UDP";
                        } else if (p.contains("TCP")) {
                            protocol = "TCP";
                        }
                    }

                    if (protocol.equals("TCP")) {
                        JSONArray targets =
                                item.optJSONArray("probe_targets");

                        if (targets != null && targets.length() > 0) {
                            JSONObject target =
                                    targets.optJSONObject(0);

                            if (target != null) {
                                port = target.optInt("port", 0);
                            }
                        }
                    }

                    if (protocol.equals("UDP") && port == 0) {
                        port = 0;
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
                            "Pool server error", e);
                }
            }

        } catch (Exception e) {
            android.util.Log.e(
                    "VpnGateParser", "Pool JSON error", e);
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
