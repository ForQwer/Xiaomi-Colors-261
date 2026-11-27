package ro.local.xiaomicolors;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import rikka.shizuku.Shizuku;

public final class ColorProfileActivity extends Activity {
    private static final int AUTHORIZE = 261;
    private static final String STOPPED = "Automatic reapplication is off.";
    private TextView status;
    private final Shizuku.OnRequestPermissionResultListener permissionResult = (request, result) -> {
        if (request == AUTHORIZE && result == PackageManager.PERMISSION_GRANTED) {
            beginService();
        } else if (request == AUTHORIZE) {
            status.setText("Allow Shizuku access to reapply profile 261.");
        }
    };

    private final BroadcastReceiver monitor = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            status.setText(intent.getBooleanExtra("active", false)
                    ? "Profile 261 will be reapplied automatically." : STOPPED);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_VERTICAL);
        int padding = (int) (24 * getResources().getDisplayMetrics().density);
        column.setPadding(padding, padding, padding, padding);

        TextView title = new TextView(this);
        title.setText("Display color profile 261");
        title.setTextSize(27);
        column.addView(title);

        status = new TextView(this);
        status.setTextSize(16);
        status.setPadding(0, padding / 2, 0, padding);
        column.addView(status);

        Button start = new Button(this);
        start.setText("Start");
        start.setOnClickListener(view -> authorizeAndStart());
        column.addView(start);

        Button stop = new Button(this);
        stop.setText("Stop");
        stop.setOnClickListener(view -> {
            stopService(new Intent(this, ColorProfileService.class));
            status.setText(STOPPED);
        });
        column.addView(stop);

        setContentView(column);
        registerReceiver(monitor, new IntentFilter(ColorProfileService.STATUS), Context.RECEIVER_NOT_EXPORTED);
        Shizuku.addRequestPermissionResultListener(permissionResult);
    }

    private void authorizeAndStart() {
        if (!Shizuku.pingBinder()) {
            status.setText("Open Shizuku and start it with wireless debugging.");
        } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            beginService();
        } else if (Shizuku.shouldShowRequestPermissionRationale()) {
            status.setText("Open Shizuku and allow Xiaomi Colors 261 in the list of authorized apps.");
        } else {
            Shizuku.requestPermission(AUTHORIZE);
        }
    }

    private void beginService() {
        startForegroundService(new Intent(this, ColorProfileService.class));
    }

    @Override
    protected void onResume() {
        super.onResume();
        int current = Settings.System.getInt(getContentResolver(), ColorProfileService.MODE_KEY, -1);
        status.setText("Current profile: " + current + ". Tap Start to reapply profile 261 when the screen wakes.");
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionResult);
        unregisterReceiver(monitor);
        super.onDestroy();
    }
}
