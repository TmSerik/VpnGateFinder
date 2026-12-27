package com.example.vpngatefinder;

import java.util.ArrayList;
import java.util.List;

public class VpnGateParser {

    public static List<VpnServer> parse(String data) {

        List<VpnServer> servers = new ArrayList<>();

        String[] lines = data.split("\n");

        for (String line : lines) {

            if (line.startsWith("*") || line.trim().isEmpty()) {
                continue;
            }

            String[] parts = line.split(",");

            if (parts.length < 15) {
                continue;
            }

            try {
                String ip = parts[1];
                String country = parts[5];
                String countryCode = parts[6];
                long speed = Long.parseLong(parts[2]);
                long ping = Long.parseLong(parts[3]);
                String hostname = parts[0];

                VpnServer server = new VpnServer(
                    country,
                    countryCode,
                    ip,
                    443,
                    "TCP",
                    ping,
                    speed,
                    hostname
                );

                servers.add(server);

            } catch (Exception ignored) {
            }
        }

        return servers;
    }
}
