package com.nexustech.tile;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;
import android.os.Handler;
import android.os.Looper;
import java.net.*;
import java.util.Enumeration;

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
            String ip = "127.0.0.1";
            long ping = -1;
            try {
                for (Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces(); en.hasMoreElements();) {
                    NetworkInterface n = en.nextElement();
                    for (Enumeration<InetAddress> ea = n.getInetAddresses(); ea.hasMoreElements();) {
                        InetAddress a = ea.nextElement();
                        if (!a.isLoopbackAddress() && a instanceof Inet4Address) {
                            ip = a.getHostAddress();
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
                String result = (finalPing >= 0) ? ("البنق: " + finalPing + "ms") : "فشل الاتصال";
                if (tile != null) {
                    tile.setState(Tile.STATE_ACTIVE);
                    tile.setSubtitle(result);
                    tile.updateTile();
                }
                Toast.makeText(this, "📡 رادار نكسس:\n📍 IP: " + finalIp + "\n⚡ " + result, Toast.LENGTH_LONG).show();
            });
        }).start();
    }
}
