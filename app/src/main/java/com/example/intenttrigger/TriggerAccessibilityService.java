package com.example.intenttrigger;

import android.accessibilityservice.AccessibilityService;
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

    public static final List<String> LOGS = Collections.synchronizedList(new ArrayList<>());
    private static final int MAX_LOGS = 80;
    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    private final Map<String, Long> lastTriggerTime = new HashMap<>();

    public static void addLog(String msg) {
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
        IntentSender.send(this, pkg);
    }

    @Override
    public void onInterrupt() {
        addLog("无障碍服务被中断");
    }

    @Override
    public void onDestroy() {
        addLog("无障碍服务已销毁");
        super.onDestroy();
    }
}
