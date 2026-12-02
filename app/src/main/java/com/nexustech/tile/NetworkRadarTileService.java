package com.nexustech.tile;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import androidx.core.app.NotificationCompat;
import android.net.wifi.WifiManager;
import android.text.format.Formatter;
import java.net.*;
import java.util.Enumeration;

public class NetworkRadarTileService extends TileService {
    private static final String CH_ID = "radar_ch";

    @Override
    public void onStartListening() {
        Tile tile = getQsTile();
        if (tile != null && tile.getState() == Tile.STATE_INACTIVE) {
            tile.setLabel("📡 رادار الشبكة");
            tile.setSubtitle("اضغط للفحص");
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
                WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
                if (wm != null && wm.getConnectionInfo() != null && wm.getConnectionInfo().getIpAddress() != 0) {
                    ip = Formatter.formatIpAddress(wm.getConnectionInfo().getIpAddress());
                } else {
                    for (Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces(); en.hasMoreElements();) {
                        NetworkInterface n = en.nextElement();
                        for (Enumeration<InetAddress> ea = n.getInetAddresses(); ea.hasMoreElements();) {
                            InetAddress a = ea.nextElement();
                            if (!a.isLoopbackAddress() && a instanceof Inet4Address) {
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
                String pingStr = (finalPing >= 0) ? (finalPing + " ms") : "خطأ";
                String status = (finalPing >= 0 && finalPing <= 60) ? "ممتاز للعب 🟢" :
                               (finalPing > 60 && finalPing <= 120) ? "مقبول 🟡" : "تأخير ولاق 🔴";

                if (tile != null) {
                    tile.setState(Tile.STATE_ACTIVE);
                    tile.setLabel("⚡ " + pingStr);
                    tile.setSubtitle("📍 " + finalIp);
                    tile.updateTile();
                }

                Toast.makeText(this, "📡 رادار نكسس:\n📍 IP: " + finalIp + "\n⚡ البنق: " + pingStr + "\n🎮 " + status, Toast.LENGTH_LONG).show();

                try {
                    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm != null) {
                        nm.createNotificationChannel(new NotificationChannel(CH_ID, "رادار الشبكة", NotificationManager.IMPORTANCE_HIGH));
                    }
                    if (nm != null) {
                        NotificationCompat.Builder nb = new NotificationCompat.Builder(this, CH_ID)
                            .setSmallIcon(R.drawable.ic_radar)
                            .setContentTitle("📡 رادار نكسس: " + pingStr)
                            .setContentText("📍 IP: " + finalIp + " | " + status)
                            .setPriority(NotificationCompat.PRIORITY_HIGH)
                            .setAutoCancel(true);
                        nm.notify(101, nb.build());
                    }
                } catch (Exception ignored) {}
            });
        }).start();
    }
}
