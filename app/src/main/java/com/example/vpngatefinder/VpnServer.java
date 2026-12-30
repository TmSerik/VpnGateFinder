package com.example.vpngatefinder;

public class VpnServer {
    public String country;
    public String countryCode;
    public String ip;
    public int port;
    public String protocol;
    public String hostname;
    public boolean isFavorite = false;

    public long speed;
    public long ping;
    public long sourcePing;
    public long localTcpPing = -1;

    public boolean localPingChecked = false;

    public String vpnStatus = "unknown";
    public String probeReason = "";
    public String configPath = "";
    public String firstSeenAt = "";
    public String lastSeenAt = "";
    public String sourceUpdatedAt = "";

    public VpnServer(String country, String countryCode,
                     String ip, int port, String protocol,
                     long ping, long speed, String hostname) {
        this.country = country;
        this.countryCode = countryCode;
        this.ip = ip;
        this.port = port;
        this.protocol = protocol;
        this.ping = ping;
        this.sourcePing = ping;
        this.speed = speed;
        this.hostname = hostname;
    }

    public VpnServer(String country, String countryCode,
                     String ip, int port, String protocol,
                     long ping, long speed, String hostname,
                     String vpnStatus, String probeReason,
                     String configPath, String firstSeenAt,
                     String lastSeenAt, String sourceUpdatedAt) {

        this(country, countryCode, ip, port, protocol,
                ping, speed, hostname);

        this.vpnStatus = vpnStatus;
        this.probeReason = probeReason;
        this.configPath = configPath;
        this.firstSeenAt = firstSeenAt;
        this.lastSeenAt = lastSeenAt;
        this.sourceUpdatedAt = sourceUpdatedAt;
    }

    public void setLocalTcpPing(long value) {
        this.localTcpPing = value;
        this.localPingChecked = true;
        this.ping = value;
    }
}
