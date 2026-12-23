package com.example.intenttrigger;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TriggerAccessibilityService extends AccessibilityService {

    private static final String TAG = "IntentTrigger";
    private static final String FLCLASH_PACKAGE = "com.fclash.app";
    private static final long AUTO_RETURN_DEADLINE_MS = 8000L;
    private static final long AUTO_RETURN_FIRST_DELAY_MS = 300L;
    private static final long AUTO_RETURN_POLL_MS = 200L;

    public static final List<String> LOGS = Collections.synchronizedList(new ArrayList<>());
    private static final int MAX_LOGS = 80;
    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    private final Map<String, Long> lastTriggerTime = new HashMap<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String returnToPackage;
    private long returnDeadlineMs;
    private boolean returnCheckScheduled;
    private int returnChecks;

    private final Runnable returnCheckRunnable = new Runnable() {
        @Override
        public void run() {
            returnCheckScheduled = false;
            checkAndReturn();
        }
    };

    private final Runnable clearPendingRunnable = new Runnable() {
        @Override
        public void run() {
            if (returnToPackage != null && System.currentTimeMillis() >= returnDeadlineMs) {
                returnToPackage = null;
            }
        }
    };

    public static void addLog(String msg) {
        Log.i(TAG, msg);
        synchronized (LOGS) {
            LOGS.add(TIME_FMT.format(new Date()) + "  " + msg);
            while (LOGS.size() > MAX_LOGS) {
                LOGS.remove(0);
            }
        }
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        addLog("无障碍服务已连接，开始监听");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;

        int type = event.getEventType();
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                && type != AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            return;
        }

        CharSequence pkgSeq = event.getPackageName();
        if (pkgSeq == null) return;
        String pkg = pkgSeq.toString().trim();

        if (FLCLASH_PACKAGE.equals(pkg)) {
            if (returnToPackage != null
                    && !returnCheckScheduled
                    && System.currentTimeMillis() <= returnDeadlineMs) {
                addLog("FlClash 已启动，等待 VPN 连接后自动切回");
                returnChecks = 0;
                scheduleReturnCheck(AUTO_RETURN_FIRST_DELAY_MS);
            }
            return;
        }

        String watchStr = Config.getWatchPackages(this);
        if (watchStr == null || watchStr.trim().isEmpty()) return;

        boolean matched = false;
        for (String item : watchStr.split(",")) {
            if (pkg.equalsIgnoreCase(item.trim())) {
                matched = true;
                break;
            }
        }
        if (!matched) return;

        long now = System.currentTimeMillis();
        long debounce = Config.getDebounceMs(this);
        Long last = lastTriggerTime.get(pkg);
        if (last != null && (now - last) < debounce) {
            return;
        }
        lastTriggerTime.put(pkg, now);

        addLog("检测到前台应用: " + pkg);
        if (isVpnActive()) {
            addLog("VPN 已在运行，跳过重复启动");
            return;
        }

        returnToPackage = pkg;
        returnDeadlineMs = now + AUTO_RETURN_DEADLINE_MS;
        returnChecks = 0;
        returnCheckScheduled = false;
        handler.removeCallbacks(returnCheckRunnable);
        handler.removeCallbacks(clearPendingRunnable);
        handler.postDelayed(clearPendingRunnable, AUTO_RETURN_DEADLINE_MS + 100L);

        IntentSender.send(this, pkg);
    }

    private boolean isVpnActive() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            Network network = cm.getActiveNetwork();
            if (network == null) return false;
            NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);
            return capabilities != null
                    && capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
        } catch (Exception e) {
            Log.w(TAG, "VPN state check failed", e);
            return false;
        }
    }

    private void scheduleReturnCheck(long delayMs) {
        if (returnCheckScheduled) return;
        returnCheckScheduled = true;
        handler.postDelayed(returnCheckRunnable, delayMs);
    }

    private void checkAndReturn() {
        if (returnToPackage == null) return;

        long now = System.currentTimeMillis();
        if (now > returnDeadlineMs) {
            addLog("自动切回超时：未确认 VPN 已启动");
            returnToPackage = null;
            return;
        }

        if (!isVpnActive()) {
            if (returnChecks == 0) {
                addLog("等待 VPN 连接就绪后自动切回");
            }
            returnChecks++;
            scheduleReturnCheck(AUTO_RETURN_POLL_MS);
            return;
        }

        String sourcePackage = returnToPackage;
        returnToPackage = null;
        addLog("VPN 已连接，自动切回: " + sourcePackage);
        launchSourceApp(sourcePackage);
    }

    private void launchSourceApp(String packageName) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch == null) {
            launch = new Intent(Intent.ACTION_MAIN);
            launch.addCategory(Intent.CATEGORY_LAUNCHER);
            launch.setPackage(packageName);
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            startActivity(launch);
            addLog("已自动切回原应用: " + packageName);
        } catch (Exception e) {
            addLog("自动切回失败: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
    }

    @Override
    public void onInterrupt() {
        addLog("无障碍服务被中断");
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(returnCheckRunnable);
        handler.removeCallbacks(clearPendingRunnable);
        addLog("无障碍服务已销毁");
        super.onDestroy();
    }
}
