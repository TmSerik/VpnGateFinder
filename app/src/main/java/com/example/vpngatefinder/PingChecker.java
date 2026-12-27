package com.example.vpngatefinder;

import java.net.InetSocketAddress;
import java.net.Socket;

public class PingChecker {

    public static long checkTcpPing(String ip, int port) {

        long start = System.currentTimeMillis();

        try (Socket socket = new Socket()) {

            socket.connect(
                new InetSocketAddress(ip, port),
                3000
            );

            return System.currentTimeMillis() - start;

        } catch (Exception e) {
            return -1;
        }
    }
}
