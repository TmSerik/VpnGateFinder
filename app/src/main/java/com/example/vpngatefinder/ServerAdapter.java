package com.example.vpngatefinder;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

public class ServerAdapter extends BaseAdapter {

    private Context context;
    private List<VpnServer> servers;

    public ServerAdapter(Context context, List<VpnServer> servers) {
        this.context = context;
        this.servers = servers;
    }

    @Override
    public int getCount() {
        return servers.size();
    }

    @Override
    public Object getItem(int position) {
        return servers.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView,
                        ViewGroup parent) {

        VpnServer server = servers.get(position);

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 16, 20, 16);
        layout.setBackgroundColor(Color.rgb(35, 35, 48));

        TextView country = new TextView(context);
        country.setText(server.country + " (" + server.countryCode + ")");
        country.setTextColor(Color.WHITE);
        country.setTextSize(18);

        TextView details = new TextView(context);
        details.setText(
            "IP: " + server.ip +
            "\nPort: " + server.port +
            "\nProtocol: " + server.protocol +
            "\nVPN Gate Ping: " + server.ping + " ms"
        );

        details.setTextColor(Color.LTGRAY);
        details.setTextSize(14);

        layout.addView(country);
        layout.addView(details);

        return layout;
    }
}
