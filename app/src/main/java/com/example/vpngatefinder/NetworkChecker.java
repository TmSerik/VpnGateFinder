package com.example.vpngatefinder;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

public class NetworkChecker {

    public static String getNetworkType(Context context) {

        ConnectivityManager cm =
            (ConnectivityManager) context.getSystemService(
                Context.CONNECTIVITY_SERVICE
            );

        if (cm == null) return "Unknown";

        Network network = cm.getActiveNetwork();

        if (network == null) return "No connection";

        NetworkCapabilities caps =
            cm.getNetworkCapabilities(network);

        if (caps == null) return "Unknown";

        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return "Wi-Fi";
        }

        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            return "Mobile data";
        }

        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            return "Ethernet";
        }

        return "Other network";
    }
}
