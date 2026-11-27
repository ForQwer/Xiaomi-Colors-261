package ro.local.xiaomicolors;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import rikka.shizuku.Shizuku;

public final class ColorProfileService extends Service {
    static final String MODE_KEY = "display_color_mode";
    static final int PROFILE = 261;
    static final String STOP = "ro.local.xiaomicolors.STOP";
    static final String STATUS = "ro.local.xiaomicolors.STATUS";
    private static final String CHANNEL = "color_profile";
    private static final String TAG = "XiaomiColor261";
    private static final int NOTIFICATION_ID = 261;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable applyProfile = this::applyWhenUnlocked;
    private final ExecutorService writes = Executors.newSingleThreadExecutor();
    private final AtomicBoolean writing = new AtomicBoolean();
    private final Shizuku.OnBinderDeadListener shizukuStopped = this::stopSelf;
    private PowerManager power;
    private boolean registered;
    private Shizuku.UserServiceArgs writerArgs;
    private IColorProfileWriter writer;
    private long lastWrite;
    private long burstStarted;
    private int burstWrites;

    private final ContentObserver profileChanges = new ContentObserver(handler) {
        @Override
        public void onChange(boolean selfChange) {
            if (power.isInteractive()) {
                handler.post(applyProfile);
            }
        }
    };

    private final ServiceConnection writerConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            writer = IColorProfileWriter.Stub.asInterface(binder);
            sendStatus(true);
            scheduleApply();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            writer = null;
            stopSelf();
        }
    };

    private final BroadcastReceiver screenEvents = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            handler.removeCallbacks(applyProfile);
            if (!Intent.ACTION_SCREEN_OFF.equals(intent.getAction())) {
                burstWrites = 0;
                scheduleApply();
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        power = getSystemService(PowerManager.class);
        writerArgs = new Shizuku.UserServiceArgs(new ComponentName(this, ColorProfileWriter.class))
                .version(3).processNameSuffix("profile_writer").daemon(false);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!"madrid".equals(Build.DEVICE) || !Shizuku.pingBinder()
                || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED
                || Shizuku.getUid() != 2000) {
            Log.w(TAG, "Requires the Xiaomi 18 Pro Max and authorized Shizuku running as shell.");
            stopSelf();
            return START_NOT_STICKY;
        }

        startForeground(NOTIFICATION_ID, notification());
        if (!registered) {
            IntentFilter filters = new IntentFilter();
            filters.addAction(Intent.ACTION_SCREEN_ON);
            filters.addAction(Intent.ACTION_SCREEN_OFF);
            filters.addAction(Intent.ACTION_USER_PRESENT);
            registerReceiver(screenEvents, filters, Context.RECEIVER_NOT_EXPORTED);
            getContentResolver().registerContentObserver(
                    Settings.System.getUriFor(MODE_KEY), false, profileChanges);
            registered = true;
            Shizuku.addBinderDeadListener(shizukuStopped);
            try {
                Shizuku.bindUserService(writerArgs, writerConnection);
            } catch (RuntimeException error) {
                Log.e(TAG, "Connecting to Shizuku failed", error);
                stopSelf();
                return START_NOT_STICKY;
            }
        }
        scheduleApply();
        return START_NOT_STICKY;
    }

    private void scheduleApply() {
        handler.removeCallbacks(applyProfile);
        handler.post(applyProfile);
        handler.postDelayed(applyProfile, 100);
        handler.postDelayed(applyProfile, 400);
        handler.postDelayed(applyProfile, 900);
    }

    private void applyWhenUnlocked() {
        IColorProfileWriter activeWriter = writer;
        if (activeWriter == null || !power.isInteractive()) {
            return;
        }
        if (Settings.System.getInt(getContentResolver(), MODE_KEY, -1) == PROFILE) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (now - burstStarted >= 8_000) {
            burstStarted = now;
            burstWrites = 0;
        }
        if (burstWrites >= 4) {
            return;
        }
        long wait = 200 - (now - lastWrite);
        if (wait > 0) {
            handler.postDelayed(applyProfile, wait);
            return;
        }
        if (!writing.compareAndSet(false, true)) {
            return;
        }
        lastWrite = now;
        burstWrites++;
        writes.execute(() -> {
            try {
                if (activeWriter.apply()) {
                    Log.i(TAG, "Reapplied display color profile " + PROFILE);
                } else {
                    Log.e(TAG, "The settings command failed");
                    handler.post(this::stopSelf);
                }
            } catch (RemoteException error) {
                Log.e(TAG, "Shizuku writer disconnected", error);
                handler.post(this::stopSelf);
            } finally {
                writing.set(false);
            }
        });
    }

    private Notification notification() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(
                CHANNEL, "Display color profile 261", NotificationManager.IMPORTANCE_LOW));
        int immutable = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent app = PendingIntent.getActivity(this, 1,
                new Intent(this, ColorProfileActivity.class), immutable);
        PendingIntent stop = PendingIntent.getService(this, 2,
                new Intent(this, ColorProfileService.class).setAction(STOP), immutable);
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("Display color profile 261 is active")
                .setContentText("Reapplies profile 261 when the screen wakes.")
                .setContentIntent(app)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(new Notification.Action.Builder(null, "Stop", stop).build())
                .build();
    }

    private void sendStatus(boolean active) {
        sendBroadcast(new Intent(STATUS).setPackage(getPackageName()).putExtra("active", active));
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(applyProfile);
        if (registered) {
            unregisterReceiver(screenEvents);
            getContentResolver().unregisterContentObserver(profileChanges);
            Shizuku.removeBinderDeadListener(shizukuStopped);
            if (Shizuku.pingBinder()) {
                try {
                    Shizuku.unbindUserService(writerArgs, writerConnection, true);
                } catch (RuntimeException error) {
                    Log.w(TAG, "Shizuku writer already stopped", error);
                }
            }
        }
        writes.shutdownNow();
        stopForeground(STOP_FOREGROUND_REMOVE);
        sendStatus(false);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
