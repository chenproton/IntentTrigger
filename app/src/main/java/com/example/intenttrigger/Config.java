package com.example.intenttrigger;

import android.content.Context;
import android.content.SharedPreferences;

public class Config {
    private static final String PREF = "intent_trigger_prefs";

    public static SharedPreferences getPrefs(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static String getWatchPackages(Context ctx) {
        return getPrefs(ctx).getString("watch_packages", "com.twitter.android,com.openai.chatgpt");
    }

    public static String getTargetPackage(Context ctx) {
        return getPrefs(ctx).getString("target_package", "com.fclash.app");
    }

    public static String getAction(Context ctx) {
        return getPrefs(ctx).getString("action", "com.fclash.app.action.START");
    }

    public static String getComponentClass(Context ctx) {
        return getPrefs(ctx).getString("component_class", "");
    }

    public static int getMode(Context ctx) {
        return getPrefs(ctx).getInt("mode", 0);
    }

    public static long getDebounceMs(Context ctx) {
        try {
            return Long.parseLong(getPrefs(ctx).getString("debounce_ms", "5000"));
        } catch (Exception e) {
            return 5000L;
        }
    }

    public static void save(Context ctx, String watch, String target, String action,
                            String component, int mode, String debounce) {
        getPrefs(ctx).edit()
                .putString("watch_packages", watch)
                .putString("target_package", target)
                .putString("action", action)
                .putString("component_class", component)
                .putInt("mode", mode)
                .putString("debounce_ms", debounce)
                .apply();
    }
}
