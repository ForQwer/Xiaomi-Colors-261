package ro.local.xiaomicolors;

import android.content.Context;
import android.os.Binder;
import android.util.Log;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

public final class ColorProfileWriter extends IColorProfileWriter.Stub {
    private final int appUid;

    public ColorProfileWriter(Context context) {
        appUid = context.getApplicationInfo().uid;
    }

    @Override
    public boolean apply() {
        if (Binder.getCallingUid() != appUid) {
            return false;
        }
        try {
            Process command = new ProcessBuilder("/system/bin/cmd", "settings", "--user", "current",
                    "put", "system", "display_color_mode", "261").redirectErrorStream(true).start();
            if (!command.waitFor(3, TimeUnit.SECONDS)) {
                command.destroyForcibly();
                return false;
            }
            return command.exitValue() == 0;
        } catch (IOException error) {
            Log.e("XiaomiColor261", "Could not run the display settings command", error);
            return false;
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    @Override
    public void destroy() {
        if (Binder.getCallingUid() == 2000 || Binder.getCallingUid() == appUid) {
            System.exit(0);
        }
    }
}
