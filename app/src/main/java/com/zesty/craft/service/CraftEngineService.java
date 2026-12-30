package com.zesty.craft.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.zesty.craft.R;
import com.zesty.craft.core.LibLoader;
import com.zesty.craft.core.NativeBridge;
import com.zesty.craft.core.SessionConfig;
import com.zesty.craft.core.StatsStore;
import com.zesty.craft.ui.MainActivity;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Background join / match loop. Stats pushed to floating overlay.
 */
public class CraftEngineService extends Service {
    public static final String ACTION_START = "com.zesty.craft.START";
    public static final String ACTION_STOP = "com.zesty.craft.STOP";
    public static final String ACTION_STATS = "com.zesty.craft.STATS";
    public static final String EXTRA_MAP = "map_id";
    public static final String EXTRA_UID = "uid";
    public static final String EXTRA_PW = "pw";
    public static final String EXTRA_IDS = "ids";

    private static final String CH = "zc_engine";
    private static final int NID = 9002;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicLong likes = new AtomicLong(0);
    private final AtomicLong matches = new AtomicLong(0);
    private final AtomicLong joins = new AtomicLong(0);
    private final AtomicLong fails = new AtomicLong(0);
    private final AtomicLong startMs = new AtomicLong(0);

    private ExecutorService pool;
    private Handler main;
    private StatsStore stats;
    private SessionConfig cfg;

    @Override
    public void onCreate() {
        super.onCreate();
        pool = Executors.newSingleThreadExecutor();
        main = new Handler(Looper.getMainLooper());
        stats = new StatsStore(this);
        cfg = new SessionConfig(this);
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_STICKY;
        String act = intent.getAction();
        if (ACTION_STOP.equals(act)) {
            stopEngine();
            stopSelf();
            return START_NOT_STICKY;
        }
        if (ACTION_START.equals(act) || act == null) {
            String map = intent.getStringExtra(EXTRA_MAP);
            String uid = intent.getStringExtra(EXTRA_UID);
            String pw = intent.getStringExtra(EXTRA_PW);
            String ids = intent.getStringExtra(EXTRA_IDS);
            if (map != null) cfg.setMapId(map);
            if (uid != null) cfg.saveCreds(uid, "");
            if (ids != null) cfg.setIdsList(ids);
            startForeground(NID, buildNotif("Engine warm — Zesty Craft"));
            startEngine();
        }
        return START_STICKY;
    }

    private void startEngine() {
        if (!running.compareAndSet(false, true)) return;
        startMs.set(System.currentTimeMillis());
        likes.set(stats.getLikes());
        matches.set(stats.getMatches());
        joins.set(stats.getJoins());
        fails.set(stats.getFails());

        // warm native + decode one module to prove chain
        pool.execute(() -> {
            try {
                String man = LibLoader.manifest(this);
                Log.i("ZC", "modules=" + man.split("\n").length);
                // Do not fabricate game activity or success counters. Until a real,
                // authenticated backend is configured, keep the service safely idle.
                while (running.get()) {
                    broadcastStats();
                    try { Thread.sleep(5000); } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            } catch (Throwable t) {
                Log.e("ZC", "engine", t);
            }
        });
    }

    private void broadcastStats() {
        Intent i = new Intent(ACTION_STATS);
        i.setPackage(getPackageName());
        i.putExtra("likes", likes.get());
        i.putExtra("matches", matches.get());
        i.putExtra("joins", joins.get());
        i.putExtra("fails", fails.get());
        i.putExtra("runtime", (System.currentTimeMillis() - startMs.get()) / 1000);
        i.putExtra("running", running.get());
        sendBroadcast(i);
    }

    private void stopEngine() {
        running.set(false);
        if (pool != null && !pool.isShutdown()) pool.shutdownNow();
        stopForeground(true);
    }

    private Notification buildNotif(String text) {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, CH)
                .setContentTitle("Zesty Craft")
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentIntent(pi)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CH, "Zesty Engine",
                    NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Background craft engine");
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    @Override
    public void onDestroy() {
        stopEngine();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
