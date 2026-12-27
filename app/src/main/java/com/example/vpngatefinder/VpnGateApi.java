
package com.example.vpngatefinder;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class VpnGateApi {

    private static final String API_URL =
        "https://www.vpngate.net/api/iphone/";

    private static final String POOL_URL =
        "https://cdn.jsdelivr.net/gh/GeorgeXie2333/vpngate-list-mirror@latest/pool/servers.json";

    public static String downloadServers() throws Exception {
        return download(API_URL);
    }

    public static String downloadPoolServers() throws Exception {
        return download(POOL_URL);
    }

    private static String download(String address) throws Exception {

        URL url = new URL(address);

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        connection.setRequestMethod("GET");
        connection.setConnectTimeout(20000);
        connection.setReadTimeout(30000);
        connection.setRequestProperty(
                "User-Agent", "VPNGateFinder/1.0");

        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(
                            connection.getInputStream(),
                            StandardCharsets.UTF_8));

            StringBuilder result = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                result.append(line).append("\n");
            }

            reader.close();
            return result.toString();

        } finally {
            connection.disconnect();
        }
    }
public static String downloadConfig(String configPath) throws Exception {
    String url = "https://cdn.jsdelivr.net/gh/GeorgeXie2333/vpngate-list-mirror@latest/"
            + configPath;

    return download(url);
}
}
