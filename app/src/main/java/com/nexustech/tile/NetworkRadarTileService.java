package com.nexustech.tile;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;
import android.os.Handler;
import android.os.Looper;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.LinkAddress;
import android.net.Network;
import java.net.*;

public class NetworkRadarTileService extends TileService {
    @Override
    public void onStartListening() {
        Tile tile = getQsTile();
        if (tile != null) {
            tile.setState(Tile.STATE_INACTIVE);
            tile.setSubtitle("اضغط للفحص 📡");
            tile.updateTile();
        }
    }

    @Override
    public void onClick() {
        Tile tile = getQsTile();
        if (tile != null) {
            tile.setState(Tile.STATE_ACTIVE);
            tile.setSubtitle("جاري الفحص...");
            tile.updateTile();
        }

        new Thread(() -> {
            String ip = "غير متصل";
            long ping = -1;
            try {
                ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
                if (cm != null) {
                    Network net = cm.getActiveNetwork();
                    LinkProperties lp = cm.getLinkProperties(net);
                    if (lp != null) {
                        for (LinkAddress la : lp.getLinkAddresses()) {
                            InetAddress a = la.getAddress();
                            if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                                ip = a.getHostAddress();
                                break;
                            }
                        }
                    }
                }
                long t0 = System.currentTimeMillis();
                Socket s = new Socket();
                s.connect(new InetSocketAddress("1.1.1.1", 53), 1500);
                ping = System.currentTimeMillis() - t0;
                s.close();
            } catch (Exception ignored) {}

            String finalIp = ip;
            long finalPing = ping;
            new Handler(Looper.getMainLooper()).post(() -> {
                String pingText = (finalPing >= 0) ? (finalPing + "ms") : "خطأ";
                if (tile != null) {
                    tile.setState(Tile.STATE_ACTIVE);
                    tile.setSubtitle(finalIp + " • " + pingText);
                    tile.updateTile();
                }
                Toast.makeText(this, "📡 رادار نكسس:\n📍 IP: " + finalIp + "\n⚡ البنق: " + pingText, Toast.LENGTH_LONG).show();
            });
        }).start();
    }
}
