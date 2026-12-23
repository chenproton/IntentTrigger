package com.example.intenttrigger;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

public class MainActivity extends Activity {

    private static final int COLOR_BG = 0xFFF4F7FB;
    private static final int COLOR_SURFACE = 0xFFFFFFFF;
    private static final int COLOR_TEXT = 0xFF182235;
    private static final int COLOR_SUBTEXT = 0xFF6B7A90;
    private static final int COLOR_HINT = 0xFF8795A8;
    private static final int COLOR_BORDER = 0xFFDFE7F1;
    private static final int COLOR_INPUT = 0xFFF7F9FC;
    private static final int COLOR_PRIMARY = 0xFF2563EB;
    private static final int COLOR_PRIMARY_SOFT = 0xFFEDF3FF;
    private static final int COLOR_PRIMARY_TEXT = 0xFF1D4ED8;
    private static final int COLOR_NEUTRAL_BG = 0xFFF1F5F9;
    private static final int COLOR_NEUTRAL_TEXT = 0xFF344256;
    private static final int COLOR_SUCCESS_BG = 0xFFE8F8EF;
    private static final int COLOR_SUCCESS_TEXT = 0xFF137A4A;
    private static final int COLOR_WARN_BG = 0xFFFFF3E3;
    private static final int COLOR_WARN_TEXT = 0xFFB45309;
    private static final int COLOR_LOG_TEXT = 0xFF334155;

    private EditText etWatch;
    private EditText etTarget;
    private EditText etAction;
    private EditText etComponent;
    private EditText etDebounce;
    private Spinner spMode;
    private TextView tvAccStatus;
    private TextView tvOverlayStatus;
    private TextView tvLogs;

    private Boolean lastAccOn;
    private Boolean lastOverlayOn;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            refreshStatusAndLogs();
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        applySystemBars();
        setContentView(buildUi());
        loadConfig();
        refreshStatusAndLogs();
        handler.post(refreshRunnable);
    }

    private void applySystemBars() {
        Window window = getWindow();
        window.setStatusBarColor(COLOR_BG);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.setNavigationBarColor(COLOR_BG);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setNavigationBarContrastEnforced(false);
        }
        int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        window.getDecorView().setSystemUiVisibility(flags);
    }

    private ScrollView buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(COLOR_BG);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COLOR_BG);
        root.setPadding(dp(20), dp(20), dp(20), dp(32));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("应用启动发 Intent");
        title.setTextSize(26f);
        title.setTextColor(COLOR_TEXT);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        title.setLetterSpacing(-0.015f);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("打开指定应用时，自动发送自定义 Intent");
        subtitle.setTextSize(14f);
        subtitle.setTextColor(COLOR_SUBTEXT);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = dp(6);
        root.addView(subtitle, subtitleParams);

        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        tvAccStatus = createStatusChip();
        tvOverlayStatus = createStatusChip();
        LinearLayout.LayoutParams leftChip = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        leftChip.rightMargin = dp(5);
        statusRow.addView(tvAccStatus, leftChip);
        LinearLayout.LayoutParams rightChip = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rightChip.leftMargin = dp(5);
        statusRow.addView(tvOverlayStatus, rightChip);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = dp(16);
        root.addView(statusRow, statusParams);

        addGap(root, 18);

        LinearLayout configCard = createCard();
        root.addView(configCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addSectionTitle(configCard, "触发配置");

        etWatch = createEdit(false);
        addField(configCard, "监控包名（英文逗号分隔）", etWatch);

        etTarget = createEdit(false);
        addField(configCard, "目标包名（FlClash）", etTarget);

        etAction = createEdit(false);
        addField(configCard, "Intent Action", etAction);

        etComponent = createEdit(false);
        addField(configCard, "Component / Activity（可选）", etComponent);

        spMode = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{
                        "0 · 自动（优先 Activity）",
                        "1 · 仅 Activity",
                        "2 · 仅 Broadcast",
                        "3 · 仅 Service"
                });
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMode.setAdapter(adapter);
        spMode.setBackground(null);
        spMode.setPadding(0, 0, 0, 0);
        addField(configCard, "发送模式", createModeBox());

        etDebounce = createEdit(true);
        addField(configCard, "同应用防抖（毫秒）", etDebounce);

        Button btnSave = addButton(configCard, "保存配置",
                COLOR_NEUTRAL_BG, COLOR_NEUTRAL_TEXT, 0x1F0F172A, 18);
        btnSave.setOnClickListener(v -> {
            saveConfig();
            TriggerAccessibilityService.addLog("配置已保存");
        });

        Button btnTest = addButton(configCard, "立即测试发送 Intent",
                COLOR_PRIMARY, Color.WHITE, 0x40FFFFFF, 10);
        btnTest.setOnClickListener(v -> {
            saveConfig();
            IntentSender.send(this, "手动测试");
        });

        addGap(root, 14);

        LinearLayout permissionCard = createCard();
        root.addView(permissionCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addSectionTitle(permissionCard, "权限引导");
        addHint(permissionCard, "按顺序开启，自动触发更稳定");

        Button btnAcc = addButton(permissionCard, "① 开启无障碍服务",
                COLOR_PRIMARY_SOFT, COLOR_PRIMARY_TEXT, 0x202563EB, 12);
        btnAcc.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        Button btnOverlay = addButton(permissionCard, "② 开启悬浮窗/后台启动权限",
                COLOR_PRIMARY_SOFT, COLOR_PRIMARY_TEXT, 0x202563EB, 8);
        btnOverlay.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        });

        Button btnBattery = addButton(permissionCard, "③ 忽略电池优化",
                COLOR_PRIMARY_SOFT, COLOR_PRIMARY_TEXT, 0x202563EB, 8);
        btnBattery.setOnClickListener(v -> requestIgnoreBattery());

        addHint(permissionCard, "小米 / 澎湃系统如无法从后台启动，请在应用详情中允许「后台弹出界面」");

        addGap(root, 14);

        LinearLayout logCard = createCard();
        root.addView(logCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout logHeader = new LinearLayout(this);
        logHeader.setOrientation(LinearLayout.HORIZONTAL);
        logHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView logTitle = new TextView(this);
        logTitle.setText("实时日志");
        logTitle.setTextSize(16f);
        logTitle.setTextColor(COLOR_TEXT);
        logTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        logHeader.addView(logTitle, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView logMeta = new TextView(this);
        logMeta.setText("最近 80 条");
        logMeta.setTextSize(12f);
        logMeta.setTextColor(COLOR_HINT);
        logHeader.addView(logMeta);
        logCard.addView(logHeader);

        tvLogs = new TextView(this);
        tvLogs.setTextSize(12f);
        tvLogs.setTextColor(COLOR_LOG_TEXT);
        tvLogs.setTypeface(Typeface.MONOSPACE);
        tvLogs.setLineSpacing(dp(3), 1f);
        tvLogs.setPadding(dp(14), dp(12), dp(14), dp(12));
        tvLogs.setBackground(shape(COLOR_INPUT, 14, COLOR_BORDER));
        tvLogs.setText("暂无日志");
        tvLogs.setTextIsSelectable(true);
        LinearLayout.LayoutParams logParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        logParams.topMargin = dp(12);
        logCard.addView(tvLogs, logParams);

        return scroll;
    }

    private LinearLayout createCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackground(shape(COLOR_SURFACE, 22, COLOR_BORDER));
        card.setElevation(dp(1));
        return card;
    }

    private TextView createStatusChip() {
        TextView tv = new TextView(this);
        tv.setTextSize(13f);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(10), dp(9), dp(10), dp(9));
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return tv;
    }

    private void addSectionTitle(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(16f);
        tv.setTextColor(COLOR_TEXT);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        parent.addView(tv);
    }

    private void addHint(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12f);
        tv.setTextColor(COLOR_HINT);
        tv.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(5);
        parent.addView(tv, params);
    }

    private void addField(LinearLayout parent, String label, View field) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13f);
        tv.setTextColor(COLOR_SUBTEXT);
        tv.setPadding(0, dp(14), 0, dp(6));
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        parent.addView(tv);
        parent.addView(field, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private EditText createEdit(boolean number) {
        EditText et = new EditText(this);
        et.setSingleLine(true);
        et.setTextSize(15f);
        et.setTextColor(COLOR_TEXT);
        et.setHintTextColor(COLOR_HINT);
        et.setBackground(shape(COLOR_INPUT, 12, COLOR_BORDER));
        et.setPadding(dp(14), dp(12), dp(14), dp(12));
        et.setSelectAllOnFocus(true);
        et.setIncludeFontPadding(false);
        if (number) {
            et.setInputType(InputType.TYPE_CLASS_NUMBER);
        } else {
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        }
        return et;
    }

    private View createModeBox() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackground(shape(COLOR_INPUT, 12, COLOR_BORDER));
        box.setPadding(dp(5), 0, dp(4), 0);

        box.addView(spMode, new LinearLayout.LayoutParams(
                0, dp(50), 1f));

        TextView arrow = new TextView(this);
        arrow.setText("▾");
        arrow.setTextSize(18f);
        arrow.setTextColor(COLOR_SUBTEXT);
        arrow.setGravity(Gravity.CENTER);
        arrow.setPadding(dp(6), 0, dp(10), 0);
        arrow.setContentDescription("展开选项");
        arrow.setOnClickListener(v -> spMode.performClick());
        box.addView(arrow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return box;
    }

    private Button addButton(LinearLayout parent, String text,
                             int bgColor, int textColor, int rippleColor, float topMarginDp) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(15f);
        b.setTextColor(textColor);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        b.setSingleLine(true);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(12), 0, dp(12), 0);
        b.setStateListAnimator(null);
        b.setElevation(0f);
        b.setBackground(rippleBackground(bgColor, 14, rippleColor));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        params.topMargin = dp(topMarginDp);
        parent.addView(b, params);
        return b;
    }

    private void addGap(LinearLayout parent, float heightDp) {
        View gap = new View(this);
        parent.addView(gap, new LinearLayout.LayoutParams(1, dp(heightDp)));
    }

    private Drawable rippleBackground(int fillColor, float radiusDp, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor),
                shape(fillColor, radiusDp, 0), null);
    }

    private GradientDrawable shape(int fillColor, float radiusDp, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fillColor);
        drawable.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) {
            drawable.setStroke(Math.max(1, dp(1)), strokeColor);
        }
        return drawable;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @SuppressLint("BatteryLife")
    private void requestIgnoreBattery() {
        try {
            Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            intent.setData(Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        }
    }

    private void loadConfig() {
        etWatch.setText(Config.getWatchPackages(this));
        etTarget.setText(Config.getTargetPackage(this));
        etAction.setText(Config.getAction(this));
        etComponent.setText(Config.getComponentClass(this));
        spMode.setSelection(Config.getMode(this));
        etDebounce.setText(String.valueOf(Config.getDebounceMs(this)));
    }

    private void saveConfig() {
        Config.save(
                this,
                etWatch.getText().toString().trim(),
                etTarget.getText().toString().trim(),
                etAction.getText().toString().trim(),
                etComponent.getText().toString().trim(),
                spMode.getSelectedItemPosition(),
                etDebounce.getText().toString().trim()
        );
    }

    private boolean isAccessibilityEnabled() {
        try {
            String enabled = Settings.Secure.getString(
                    getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            );
            if (enabled == null) return false;
            String fullId = getPackageName() + "/" + TriggerAccessibilityService.class.getName();
            String shortId = getPackageName() + "/." + TriggerAccessibilityService.class.getSimpleName();
            return enabled.contains(fullId) || enabled.contains(shortId);
        } catch (Exception e) {
            return false;
        }
    }

    private void updateStatusChip(TextView view, String label, boolean enabled) {
        view.setText(label + (enabled ? " · 已开启" : " · 未开启"));
        view.setTextColor(enabled ? COLOR_SUCCESS_TEXT : COLOR_WARN_TEXT);
        view.setBackground(shape(enabled ? COLOR_SUCCESS_BG : COLOR_WARN_BG, 16, 0));
    }

    private void refreshStatusAndLogs() {
        boolean accOn = isAccessibilityEnabled();
        boolean overlayOn = Settings.canDrawOverlays(this);
        if (lastAccOn == null || lastAccOn != accOn) {
            updateStatusChip(tvAccStatus, "无障碍", accOn);
            lastAccOn = accOn;
        }
        if (lastOverlayOn == null || lastOverlayOn != overlayOn) {
            updateStatusChip(tvOverlayStatus, "悬浮窗", overlayOn);
            lastOverlayOn = overlayOn;
        }

        StringBuilder sb = new StringBuilder();
        synchronized (TriggerAccessibilityService.LOGS) {
            for (String line : TriggerAccessibilityService.LOGS) {
                sb.append(line).append("\n");
            }
        }
        String logText = sb.length() == 0 ? "暂无日志" : sb.toString();
        if (!logText.equals(tvLogs.getText().toString())) {
            tvLogs.setText(logText);
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(refreshRunnable);
        super.onDestroy();
    }
}
