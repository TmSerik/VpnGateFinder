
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

    // OFFICIAL CSV PARSER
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

                if (ip.isEmpty()) continue;

                long speed = parseNumber(p[4]);
                long ping = parseNumber(p[3]);

                int port = 443;
                String protocol = "TCP";

                try {
                    byte[] decoded = Base64.decode(
                            p[14].trim(), Base64.DEFAULT);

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
                        protocol, ping, speed, hostname));

            } catch (Exception e) {
                android.util.Log.e(
                        "VpnGateParser", "CSV error", e);
            }
        }

        return servers;
    }

    // VPN GATE POOL JSON PARSER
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

            String sourceUpdatedAt =
                    root.optString("source_fetched_at", "");

            for (int i = 0; i < array.length(); i++) {

                try {
                    JSONObject item = array.getJSONObject(i);

                    String ip = item.optString("ip", "").trim();

                    if (ip.isEmpty()) continue;

                    String hostname =
                            item.optString("hostname", "");

                    String country =
                            item.optString("country_name", "Unknown");

                    String countryCode =
                            item.optString("country_code", "");

                    long sourcePing =
                            item.optLong("ping_ms", -1);

                    long speed =
                            item.optLong("speed_bps", 0);

                    String protocol = "TCP";
                    String vpnStatus = "unknown";
                    String probeReason = "";

                    JSONObject vpnProbe =
                            item.optJSONObject("vpn_probe");

                    if (vpnProbe != null) {
                        protocol = vpnProbe.optString(
                                "protocol", "tcp").toUpperCase();

                        vpnStatus = vpnProbe.optString(
                                "status", "unknown");

                    } else {
                        probeReason = item.optString(
                                "probe_reason", "");
                    }

                    if (protocol.contains("UDP")) {
                        protocol = "UDP";
                    } else {
                        protocol = "TCP";
                    }

                    if (probeReason.isEmpty()) {
                        probeReason = item.optString(
                                "probe_reason", "");
                    }

                    int port = 0;

                    JSONArray targets =
                            item.optJSONArray("probe_targets");

                    if (targets != null && targets.length() > 0) {
                        JSONObject target =
                                targets.optJSONObject(0);

                        if (target != null) {
                            port = target.optInt("port", 0);
                        }
                    }

                    JSONObject config =
                            item.optJSONObject("config");

                    String configPath = "";

                    if (config != null) {
                        configPath = config.optString(
                                "path", "");
                    }

                    String firstSeenAt =
                            item.optString("first_seen_at", "");

                    String lastSeenAt =
                            item.optString("last_seen_at", "");

                    // Gaýtalanmany IP + PORT + PROTOCOL boýunça barla
                    String uniqueKey =
                            ip + ":" + port + ":" + protocol;

                    if (!seen.add(uniqueKey)) {
                        continue;
                    }

                    servers.add(new VpnServer(
                            country,
                            countryCode,
                            ip,
                            port,
                            protocol,
                            sourcePing,
                            speed,
                            hostname,
                            vpnStatus,
                            probeReason,
                            configPath,
                            firstSeenAt,
                            lastSeenAt,
                            sourceUpdatedAt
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

    public static int parseConfigPort(String configJson) {

        try {
            JSONObject object = new JSONObject(configJson);

            String encoded = object.optString(
                    "openvpn_config_base64", "");

            if (encoded.isEmpty()) {
                encoded = object.optString("config_base64", "");
            }

            if (encoded.isEmpty()) return 0;

            byte[] decoded = Base64.decode(
                    encoded, Base64.DEFAULT);

            String config = new String(
                    decoded, StandardCharsets.UTF_8);

            java.util.regex.Matcher matcher =
                    java.util.regex.Pattern.compile(
                            "(?m)^\\s*remote\\s+\\S+\\s+(\\d+)")
                            .matcher(config);

            if (matcher.find()) {
                return Integer.parseInt(matcher.group(1));
            }

        } catch (Exception ignored) {
        }

        return 0;
    }

    public static String parseConfigProtocol(String configJson) {

        try {
            JSONObject object = new JSONObject(configJson);

            String encoded = object.optString(
                    "openvpn_config_base64", "");

            if (encoded.isEmpty()) {
                encoded = object.optString("config_base64", "");
            }

            if (encoded.isEmpty()) return "UNKNOWN";

            byte[] decoded = Base64.decode(
                    encoded, Base64.DEFAULT);

            String config = new String(
                    decoded, StandardCharsets.UTF_8);

            java.util.regex.Matcher matcher =
                    java.util.regex.Pattern.compile(
                            "(?m)^\\s*proto\\s+(\\S+)")
                            .matcher(config);

            if (matcher.find()) {
                return matcher.group(1).toUpperCase(
                        java.util.Locale.ROOT);
            }

        } catch (Exception ignored) {
        }

        return "UNKNOWN";
    }
}
