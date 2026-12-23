package com.example.intenttrigger;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

public class IntentSender {

    public static void send(Context ctx, String source) {
        String targetPkg = Config.getTargetPackage(ctx).trim();
        String action = Config.getAction(ctx).trim();
        String component = Config.getComponentClass(ctx).trim();
        int mode = Config.getMode(ctx);

        if (action.isEmpty()) {
            TriggerAccessibilityService.addLog("[" + source + "] 失败: Action 为空");
            return;
        }

        Intent intent = new Intent(action);
        if (!targetPkg.isEmpty()) {
            intent.setPackage(targetPkg);
        }

        if (!component.isEmpty() && !targetPkg.isEmpty()) {
            try {
                ComponentName cn;
                if (component.contains("/")) {
                    cn = ComponentName.unflattenFromString(
                            component.startsWith("/") ? targetPkg + component : component);
                } else if (component.startsWith(".")) {
                    cn = new ComponentName(targetPkg, targetPkg + component);
                } else {
                    cn = new ComponentName(targetPkg, component);
                }
                if (cn != null) {
                    intent.setComponent(cn);
                }
            } catch (Exception e) {
                TriggerAccessibilityService.addLog("[" + source + "] Component 警告: " + e.getMessage());
            }
        }

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        if (!Settings.canDrawOverlays(ctx)) {
            TriggerAccessibilityService.addLog("[" + source + "] 警告: 未开悬浮窗权限，后台启动可能被拦截");
        }

        if (mode == 1) {
            sendActivity(ctx, intent, source, targetPkg, action);
        } else if (mode == 2) {
            sendBroadcast(ctx, intent, source, targetPkg, action);
        } else if (mode == 3) {
            sendService(ctx, intent, source, targetPkg, action);
        } else {
            if (!sendActivity(ctx, intent, source, targetPkg, action)) {
                TriggerAccessibilityService.addLog("[" + source + "] Activity 失败，自动回退 Broadcast");
                sendBroadcast(ctx, intent, source, targetPkg, action);
            }
        }
    }

    private static boolean sendActivity(Context ctx, Intent intent, String source,
                                        String targetPkg, String action) {
        try {
            ctx.startActivity(intent);
            TriggerAccessibilityService.addLog("[" + source + "] 已发 Activity | " + action + " -> " + targetPkg);
            return true;
        } catch (Exception e) {
            TriggerAccessibilityService.addLog("[" + source + "] Activity 异常: "
                    + e.getClass().getSimpleName() + " - " + e.getMessage());
            return false;
        }
    }

    private static boolean sendBroadcast(Context ctx, Intent intent, String source,
                                         String targetPkg, String action) {
        try {
            ctx.sendBroadcast(intent);
            TriggerAccessibilityService.addLog("[" + source + "] 已发 Broadcast | " + action + " -> " + targetPkg);
            return true;
        } catch (Exception e) {
            TriggerAccessibilityService.addLog("[" + source + "] Broadcast 异常: "
                    + e.getClass().getSimpleName() + " - " + e.getMessage());
            return false;
        }
    }

    private static boolean sendService(Context ctx, Intent intent, String source,
                                       String targetPkg, String action) {
        try {
            ctx.startService(intent);
            TriggerAccessibilityService.addLog("[" + source + "] 已发 Service | " + action + " -> " + targetPkg);
            return true;
        } catch (Exception e) {
            TriggerAccessibilityService.addLog("[" + source + "] Service 异常: "
                    + e.getClass().getSimpleName() + " - " + e.getMessage());
            return false;
        }
    }
}
