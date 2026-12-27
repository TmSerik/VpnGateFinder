package com.example.vpngatefinder;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class VpnGateApi {

    private static final String API_URL =
        "https://www.vpngate.net/api/iphone/";

    public static String downloadServers() throws Exception {

        URL url = new URL(API_URL);

        HttpURLConnection connection =
            (HttpURLConnection) url.openConnection();

        connection.setRequestMethod("GET");
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);

        BufferedReader reader = new BufferedReader(
            new InputStreamReader(connection.getInputStream())
        );

        StringBuilder result = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null) {
            result.append(line).append("\n");
        }

        reader.close();
        connection.disconnect();

        return result.toString();
    }
}
