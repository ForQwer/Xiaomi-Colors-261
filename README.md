# Xiaomi Colors 261

Xiaomi Colors 261 is an independent Android app for the **Xiaomi 18 Pro Max**. It uses Shizuku to reapply display color profile **261** (found by me to be the old vibrant colorful screen color style) when the screen wakes and when HyperOS changes the profile while the screen is on. A brief color shift may be visible as the profile is reapplied.

Profile reapplication was tested on the European HyperOS build `OS4.0.7.0.XEOEUXM`. The app requires Android 14 or later and Shizuku started with debugging privileges. The wireless setup below works without a computer or root.

## 1. Install the apps

1. Install Shizuku from an [official download source](https://shizuku.rikka.app/download/).
2. Download [Xiaomi-Colors-261.apk](Xiaomi-Colors-261.apk) and open it on your phone. If Android asks, allow app installs from the browser or file manager you used to open the APK, then tap **Install**.

## 2. Enable debugging on HyperOS

1. Go to **Settings → About phone → Detailed info and specs** and tap **OS version** seven times until HyperOS confirms that developer options are enabled. [Xiaomi's developer options guide](https://www.mi.com/global/support/faq/details/KA-168765/)
2. Connect your phone to Wi-Fi.
3. Open **Settings → Additional settings → Developer options** and turn on **USB debugging** and **Wireless debugging**.

## 3. Pair and start Shizuku

1. Open **Shizuku**. Under **Start via Wireless debugging**, tap **Pairing**. Allow Shizuku notifications if prompted so you can enter the pairing code.
2. Return to **Developer options → Wireless debugging** and tap **Pair device with pairing code**. Enter the six-digit code in the Shizuku notification on the same phone.
3. Return to Shizuku and tap **Start** under **Start via Wireless debugging**. Wait until Shizuku reports that it is running. [Shizuku's wireless setup guide](https://shizuku.rikka.app/guide/setup/#start-via-wireless-debugging)

## 4. Enable profile 261

1. Open **Xiaomi Colors 261** and tap **Start**.
2. When Shizuku asks for permission, tap **Allow all the time**. The app displays **Profile 261 will be reapplied automatically.** when the service connects.
3. Lock and unlock the phone to check the result. Reopen Xiaomi Colors 261 to see the current profile. It should read **261**.

## Everyday use

- Keep Shizuku running. After a reboot, check that Shizuku is running, start it if needed, and tap **Start** again in Xiaomi Colors 261. Pairing is normally a one-time step. [Shizuku's setup guide](https://shizuku.rikka.app/guide/setup/)
- To turn off reapplying, tap **Stop** in Xiaomi Colors 261. To return to a built-in preset immediately, go to **Settings → Display & brightness → Colour scheme** and select a preset.
- If an ongoing notification appears, you can hide it from **Settings → Apps → Manage apps → Xiaomi Colors 261 → Notifications**. The **Stop** button in the app remains available.

## If setup fails

- **Shizuku rejects the pairing code or cannot find the pairing service.** Check that Shizuku can send notifications and use Wi-Fi in the background. See the [Shizuku pairing troubleshooting guide](https://shizuku.rikka.app/guide/setup/#faq).
- **You denied the Shizuku permission prompt.** Open Shizuku, find Xiaomi Colors 261 in its list of authorized apps, grant access, and tap **Start** again in Xiaomi Colors 261.
- **Shizuku is running but profile 261 does not apply.** Check that Shizuku was started via wireless debugging. If HyperOS restricts ADB permissions and your device offers **USB debugging (Security options)**, enable it in Developer options, restart Shizuku, and tap **Start** again. [Shizuku's Xiaomi troubleshooting instructions](https://shizuku.rikka.app/guide/setup/#start-via-wireless-debugging-start-by-connecting-to-a-computer-the-permission-of-adb-is-limited)

## Build from source

On Windows, install Python, JDK 17, Android SDK Platform 36, and Android SDK Build Tools 36.0.0. Set `XIAOMI_COLORS_KEYSTORE` to your signing keystore and `XIAOMI_COLORS_KEY_ALIAS` to its key alias. Run `python build.py` and enter your keystore password when prompted.
