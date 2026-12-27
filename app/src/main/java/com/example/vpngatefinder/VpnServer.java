package com.example.vpngatefinder;

public class VpnServer {

    public String country;
    public String countryCode;
    public String ip;
    public int port;
    public String protocol;
    public long ping;
    public long speed;
    public String hostname;

    public VpnServer(String country, String countryCode,
                     String ip, int port, String protocol,
                     long ping, long speed, String hostname) {

        this.country = country;
        this.countryCode = countryCode;
        this.ip = ip;
        this.port = port;
        this.protocol = protocol;
        this.ping = ping;
        this.speed = speed;
        this.hostname = hostname;
    }
}
