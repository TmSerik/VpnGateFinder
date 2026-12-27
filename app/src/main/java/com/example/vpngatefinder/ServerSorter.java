package com.example.vpngatefinder;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class ServerSorter {

    public static void sortByPing(List<VpnServer> servers) {

        Collections.sort(servers, new Comparator<VpnServer>() {
            @Override
            public int compare(VpnServer a, VpnServer b) {

                if (a.ping < 0) return 1;
                if (b.ping < 0) return -1;

                return Long.compare(a.ping, b.ping);
            }
        });
    }

    public static void sortBySpeed(List<VpnServer> servers) {

        Collections.sort(servers, new Comparator<VpnServer>() {
            @Override
            public int compare(VpnServer a, VpnServer b) {
                return Long.compare(b.speed, a.speed);
            }
        });
    }
}
