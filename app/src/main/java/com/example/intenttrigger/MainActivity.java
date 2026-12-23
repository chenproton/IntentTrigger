package com.example.intenttrigger;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

public class MainActivity extends Activity {

    private EditText etWatch;
    private EditText etTarget;
    private EditText etAction;
    private EditText etComponent;
    private EditText etDebounce;
    private Spinner spMode;
    private TextView tvStatus;
    private TextView tvLogs;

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
        setContentView(buildUi());
        loadConfig();
        handler.post(refreshRunnable);
    }

    private ScrollView buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 48);
        scroll.addView(root);

        tvStatus = new TextView(this);
        tvStatus.setTextSize(15);
        tvStatus.setPadding(0, 0, 0, 16);
        root.addView(tvStatus);

        addLabel(root, "1. 监控包名（英文逗号分隔）");
        etWatch = addEdit(root, false);

        addLabel(root, "2. 目标包名（FlClash）");
        etTarget = addEdit(root, false);

        addLabel(root, "3. Intent Action");
        etAction = addEdit(root, false);

        addLabel(root, "4. 可选 Component/Activity 类（留空即可）");
        etComponent = addEdit(root, false);

        addLabel(root, "5. 发送模式");
        spMode = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{
                        "0 - 自动（先 Activity，失败回退 Broadcast）",
                        "1 - 仅 Activity（包名 + Action）",
                        "2 - 仅 Broadcast（包名 + Action）",
                        "3 - 仅 Service（包名 + Action）"
                });
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMode.setAdapter(adapter);
        root.addView(spMode);

        addLabel(root, "6. 同一应用防抖毫秒（默认 5000）");
        etDebounce = addEdit(root, true);

        Button btnSave = addButton(root, "保存配置");
        btnSave.setOnClickListener(v -> {
            saveConfig();
            TriggerAccessibilityService.addLog("配置已保存");
        });

        Button btnTest = addButton(root, "立即测试发送 Intent");
        btnTest.setOnClickListener(v -> {
            saveConfig();
            IntentSender.send(this, "手动测试");
        });

        Button btnAcc = addButton(root, "① 开启无障碍服务");
        btnAcc.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        Button btnOverlay = addButton(root, "② 开启悬浮窗/后台启动权限");
        btnOverlay.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        });

        Button btnBattery = addButton(root, "③ 忽略电池优化");
        btnBattery.setOnClickListener(v -> requestIgnoreBattery());

        addLabel(root, "实时日志");
        tvLogs = new TextView(this);
        tvLogs.setTextSize(13);
        tvLogs.setTextColor(Color.DKGRAY);
        tvLogs.setPadding(16, 16, 16, 16);
        tvLogs.setBackgroundColor(0xFFEEEEEE);
        root.addView(tvLogs, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        return scroll;
    }

    private void addLabel(LinearLayout root, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(15);
        tv.setPadding(0, 20, 0, 6);
        root.addView(tv);
    }

    private EditText addEdit(LinearLayout root, boolean number) {
        EditText et = new EditText(this);
        et.setSingleLine(true);
        if (number) {
            et.setInputType(InputType.TYPE_CLASS_NUMBER);
        }
        root.addView(et, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return et;
    }

    private Button addButton(LinearLayout root, String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        root.addView(b, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return b;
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

    private void refreshStatusAndLogs() {
        boolean accOn = isAccessibilityEnabled();
        boolean overlayOn = Settings.canDrawOverlays(this);
        tvStatus.setText("无障碍: " + (accOn ? "已开启" : "未开启")
                + "  |  悬浮窗: " + (overlayOn ? "已开启" : "未开启"));

        StringBuilder sb = new StringBuilder();
        synchronized (TriggerAccessibilityService.LOGS) {
            for (String line : TriggerAccessibilityService.LOGS) {
                sb.append(line).append("\n");
            }
        }
        tvLogs.setText(sb.length() == 0 ? "暂无日志" : sb.toString());
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(refreshRunnable);
        super.onDestroy();
    }
}
