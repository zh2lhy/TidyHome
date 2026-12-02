package com.atang.tidyhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class MainActivity extends Activity {
    private static final String ALL = "全部";
    private static final int INK = Color.rgb(38, 48, 44);
    private static final int MUTED = Color.rgb(108, 116, 109);
    private static final int GREEN = Color.rgb(49, 95, 82);
    private static final int PAPER = Color.rgb(244, 243, 238);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private List<AppEntry> apps = new ArrayList<>();
    private SharedPreferences prefs;
    private LinearLayout sections;
    private LinearLayout chips;
    private EditText search;
    private TextView subtitle;
    private String selected = ALL;
    private volatile boolean loading;

    private final Runnable clock = new Runnable() {
        @Override public void run() {
            updateSubtitle();
            handler.postDelayed(this, 30000);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("layout", MODE_PRIVATE);
        getWindow().setStatusBarColor(PAPER);
        getWindow().setNavigationBarColor(PAPER);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        buildUi();
        loadApps();
    }

    @Override protected void onResume() {
        super.onResume();
        handler.removeCallbacks(clock);
        handler.post(clock);
        if (!apps.isEmpty()) loadApps();
    }

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(clock);
    }

    @Override public void onBackPressed() {
        if (!selected.equals(ALL) || search.getText().length() > 0) {
            selected = ALL;
            search.setText("");
            hideKeyboard();
            render();
        }
        // As a home screen, back must not accidentally finish the activity.
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private TextView text(String value, float size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setFontFeatureSettings("kern");
        return view;
    }

    private void updateSubtitle() {
        if (subtitle == null) return;
        String date = new SimpleDateFormat("M月d日 E HH:mm", Locale.CHINA).format(new Date());
        subtitle.setText(date + "  ·  " + apps.size() + " 个应用已归位");
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(PAPER);
        root.setPadding(dp(18), dp(14), dp(18), 0);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(dp(18) + insets.getSystemWindowInsetLeft(),
                    dp(14) + insets.getSystemWindowInsetTop(),
                    dp(18) + insets.getSystemWindowInsetRight(),
                    insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(70)));

        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.VERTICAL);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(heading, new LinearLayout.LayoutParams(0, -1, 1));
        TextView title = text("归位", 30, INK);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        heading.addView(title);
        subtitle = text("", 12, MUTED);
        heading.addView(subtitle);

        Button home = new Button(this);
        home.setText("设为默认桌面");
        home.setTextSize(12);
        home.setTextColor(Color.WHITE);
        home.setAllCaps(false);
        home.setBackground(rounded(GREEN, 18));
        home.setOnClickListener(v -> showDefaultHomeDialog());
        header.addView(home, new LinearLayout.LayoutParams(-2, dp(42)));

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(searchRow, new LinearLayout.LayoutParams(-1, dp(52)));
        search = new EditText(this);
        search.setHint("搜索应用");
        search.setTextSize(14);
        search.setTextColor(INK);
        search.setHintTextColor(MUTED);
        search.setSingleLine(true);
        search.setPadding(dp(16), 0, dp(16), 0);
        search.setBackground(rounded(Color.WHITE, 16));
        searchRow.addView(search, new LinearLayout.LayoutParams(0, dp(46), 1));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { render(); }
        });

        TextView tidy = text("整理", 14, GREEN);
        tidy.setGravity(Gravity.CENTER);
        tidy.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        tidy.setOnClickListener(v -> {
            selected = ALL;
            search.setText("");
            hideKeyboard();
            loadApps();
            Toast.makeText(this, "已自动分类，并按使用次数排序", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams tidyParams = new LinearLayout.LayoutParams(dp(64), dp(46));
        tidyParams.leftMargin = dp(8);
        searchRow.addView(tidy, tidyParams);

        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(0, dp(5), 0, dp(9));
        chipScroll.addView(chips);
        root.addView(chipScroll, new LinearLayout.LayoutParams(-1, dp(48)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        sections = new LinearLayout(this);
        sections.setOrientation(LinearLayout.VERTICAL);
        sections.setPadding(0, dp(2), 0, dp(28));
        scroll.addView(sections, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        renderChips();
    }

    private void renderChips() {
        chips.removeAllViews();
        addChip(ALL);
        for (String category : CategoryRules.CATEGORIES) addChip(category);
    }

    private void addChip(String category) {
        boolean active = selected.equals(category);
        TextView chip = text(category, 13, active ? Color.WHITE : MUTED);
        chip.setGravity(Gravity.CENTER);
        chip.setBackground(rounded(active ? GREEN : Color.WHITE, 16));
        chip.setOnClickListener(v -> {
            selected = category;
            render();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(62), dp(32));
        params.rightMargin = dp(8);
        chips.addView(chip, params);
    }

    private void render() {
        if (sections == null) return;
        renderChips();
        sections.removeAllViews();
        String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        Map<String, List<AppEntry>> groups = new LinkedHashMap<>();
        for (String category : CategoryRules.CATEGORIES) groups.put(category, new ArrayList<>());
        for (AppEntry app : apps) {
            if (!ALL.equals(selected) && !selected.equals(app.category)) continue;
            String searchable = (app.label + " " + app.packageName).toLowerCase(Locale.ROOT);
            if (!query.isEmpty() && !searchable.contains(query)) continue;
            groups.get(app.category).add(app);
        }

        int shown = 0;
        for (Map.Entry<String, List<AppEntry>> group : groups.entrySet()) {
            List<AppEntry> entries = group.getValue();
            if (entries.isEmpty()) continue;
            sortApps(entries);
            sections.addView(categoryCard(group.getKey(), entries));
            shown += entries.size();
        }
        if (shown == 0) {
            TextView empty = text(apps.isEmpty() ? "正在读取应用…" : "没有找到匹配的应用", 15, MUTED);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(80), 0, dp(80));
            sections.addView(empty, new LinearLayout.LayoutParams(-1, -2));
        }
        TextView hint = text("长按图标可改分类 · 点“整理”恢复完整列表", 12, MUTED);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(8), 0, dp(20));
        sections.addView(hint);
        updateSubtitle();
    }

    private void sortApps(List<AppEntry> entries) {
        final Collator collator = Collator.getInstance(Locale.CHINA);
        Collections.sort(entries, (a, b) -> {
            if (a.launches != b.launches) return Integer.compare(b.launches, a.launches);
            return collator.compare(a.label, b.label);
        });
    }

    private View categoryCard(String category, List<AppEntry> entries) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(12), dp(10), dp(8));
        card.setBackground(rounded(Color.WHITE, 22));
        card.setElevation(dp(1));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.bottomMargin = dp(14);
        card.setLayoutParams(cardParams);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setPadding(dp(6), 0, dp(6), dp(5));
        card.addView(heading, new LinearLayout.LayoutParams(-1, dp(34)));
        TextView name = text(category, 17, INK);
        name.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        heading.addView(name, new LinearLayout.LayoutParams(0, -1, 1));
        heading.addView(text(entries.size() + " 个", 12, MUTED));

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        grid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
        card.addView(grid, new LinearLayout.LayoutParams(-1, -2));
        int itemWidth = (getResources().getDisplayMetrics().widthPixels - dp(56)) / 4;
        for (AppEntry app : entries) {
            View item = appView(app);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = itemWidth;
            params.height = -2;
            grid.addView(item, params);
        }
        return card;
    }

    private View appView(AppEntry app) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(dp(3), dp(9), dp(3), dp(8));
        TypedValue value = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, value, true);
        item.setBackgroundResource(value.resourceId);
        item.setContentDescription(app.label + "，" + app.category);

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(app.icon);
        icon.setContentDescription(app.label);
        item.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView label = text(app.label, 12, INK);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setPadding(dp(2), dp(6), dp(2), 0);
        item.addView(label, new LinearLayout.LayoutParams(-1, dp(24)));

        item.setOnClickListener(v -> launch(app));
        item.setOnLongClickListener(v -> {
            showMoveDialog(app);
            return true;
        });
        return item;
    }

    private void loadApps() {
        if (loading) return;
        loading = true;
        new Thread(() -> {
            List<AppEntry> loaded = new ArrayList<>();
            String failure = null;
            try {
                PackageManager pm = getPackageManager();
                Intent query = new Intent(Intent.ACTION_MAIN);
                query.addCategory(Intent.CATEGORY_LAUNCHER);
                List<ResolveInfo> resolved = pm.queryIntentActivities(query, 0);
                Set<String> seen = new HashSet<>();
                for (ResolveInfo info : resolved) {
                    if (info.activityInfo == null) continue;
                    String pkg = info.activityInfo.packageName;
                    if (getPackageName().equals(pkg)) continue;
                    ComponentName componentName = new ComponentName(pkg, info.activityInfo.name);
                    String component = componentName.flattenToString();
                    if (!seen.add(component)) continue;
                    CharSequence rawLabel = info.loadLabel(pm);
                    String label = rawLabel == null ? pkg : rawLabel.toString().trim();
                    String manual = prefs.getString("cat_" + component, null);
                    String category = CategoryRules.isValid(manual) ? manual
                            : CategoryRules.detect(pkg, label, info.activityInfo.applicationInfo.category);
                    Drawable icon;
                    try {
                        icon = info.loadIcon(pm);
                    } catch (RuntimeException error) {
                        icon = pm.getDefaultActivityIcon();
                    }
                    int launches = prefs.getInt("launch_" + component, 0);
                    loaded.add(new AppEntry(component, pkg, info.activityInfo.name,
                            label, category, icon, launches));
                }
            } catch (RuntimeException error) {
                failure = error.getClass().getSimpleName() + ": " + error.getMessage();
            }
            final String errorMessage = failure;
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                apps = loaded;
                loading = false;
                render();
                if (errorMessage != null) {
                    Toast.makeText(this, "读取应用失败：" + errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        }, "app-loader").start();
    }

    private void launch(AppEntry app) {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            intent.setComponent(ComponentName.unflattenFromString(app.component));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(intent);
            prefs.edit().putInt("launch_" + app.component, app.launches + 1).apply();
        } catch (RuntimeException error) {
            Toast.makeText(this, "这个应用暂时打不开", Toast.LENGTH_SHORT).show();
        }
    }

    private void showMoveDialog(AppEntry app) {
        int current = 0;
        for (int i = 0; i < CategoryRules.CATEGORIES.length; i++) {
            if (CategoryRules.CATEGORIES[i].equals(app.category)) current = i;
        }
        new AlertDialog.Builder(this)
                .setTitle(app.label)
                .setSingleChoiceItems(CategoryRules.CATEGORIES, current, (dialog, which) -> {
                    prefs.edit().putString("cat_" + app.component,
                            CategoryRules.CATEGORIES[which]).apply();
                    dialog.dismiss();
                    loadApps();
                })
                .setNeutralButton("应用详情", (dialog, which) -> openAppDetails(app))
                .setNegativeButton("取消", null)
                .show();
    }

    private void openAppDetails(AppEntry app) {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + app.packageName)));
        } catch (RuntimeException error) {
            Toast.makeText(this, "打不开应用详情", Toast.LENGTH_SHORT).show();
        }
    }

    private void showDefaultHomeDialog() {
        new AlertDialog.Builder(this)
                .setTitle("让归位接管桌面")
                .setMessage("在系统设置里把“归位”设为默认桌面。原来的桌面不会被删除，随时能切回去。\n\n它不读取原桌面的布局，而是把已安装应用重新自动分类。")
                .setPositiveButton("去设置", (dialog, which) -> {
                    try {
                        startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
                    } catch (RuntimeException error) {
                        startActivity(new Intent(Settings.ACTION_SETTINGS));
                    }
                })
                .setNegativeButton("以后再说", null)
                .show();
    }

    private void hideKeyboard() {
        View focused = getCurrentFocus();
        if (focused == null) return;
        InputMethodManager manager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        manager.hideSoftInputFromWindow(focused.getWindowToken(), 0);
        focused.clearFocus();
    }
}
