package com.example.vpngatefinder;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

public class VpnGateApi {

    private static final String API_URL =
            "https://www.vpngate.net/api/iphone/";

    // Bir CDN işlemese, indiki CDN awtomatiki synalýar.
    private static final List<String> CDN_BASES = Arrays.asList(
            "https://cdn.jsdelivr.net/gh/GeorgeXie2333/vpngate-list-mirror@latest/",
            "https://fastly.jsdelivr.net/gh/GeorgeXie2333/vpngate-list-mirror@latest/",
            "https://gcore.jsdelivr.net/gh/GeorgeXie2333/vpngate-list-mirror@latest/",
            "https://testingcf.jsdelivr.net/gh/GeorgeXie2333/vpngate-list-mirror@latest/",
            "https://quantil.jsdelivr.net/gh/GeorgeXie2333/vpngate-list-mirror@latest/"
    );

    private static final String POOL_PATH = "pool/servers.json";

    public static String downloadServers() throws Exception {
        return download(API_URL);
    }

    public static String downloadPoolServers() throws Exception {
        return downloadFromCdn(POOL_PATH);
    }

    public static String downloadConfig(String configPath) throws Exception {
        if (configPath == null || configPath.trim().isEmpty()) {
            throw new IllegalArgumentException("Config path boş");
        }
        String safePath = configPath.startsWith("/")
                ? configPath.substring(1) : configPath;
        return downloadFromCdn(safePath);
    }

    private static String downloadFromCdn(String path) throws Exception {
        Exception lastError = null;
        for (String base : CDN_BASES) {
            try {
                return download(base + path);
            } catch (Exception error) {
                lastError = error;
            }
        }
        throw new Exception("Ähli jsDelivr CDN çeşmeleri işlemmedi", lastError);
    }

    private static String download(String address) throws Exception {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(address);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(20000);
            connection.setRequestProperty("User-Agent", "VPNGateFinder/1.0");
            connection.setRequestProperty("Cache-Control", "no-cache");

            int response = connection.getResponseCode();
            if (response < 200 || response >= 300) {
                throw new Exception("HTTP " + response + " from " + address);
            }

            StringBuilder result = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    result.append(line).append('\n');
                }
            }
            return result.toString();
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
}