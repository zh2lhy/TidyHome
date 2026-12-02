package com.atang.tidyhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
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
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class MainActivity extends Activity {
    private static final String ALL = "全部";
    private static final long SEARCH_DEBOUNCE_MS = 160;
    private static final long PACKAGE_RELOAD_DELAY_MS = 900;

    private static final class Palette {
        final int ink;
        final int muted;
        final int accent;
        final int paper;
        final int card;
        final boolean dark;

        Palette(boolean dark) {
            this.dark = dark;
            if (dark) {
                this.ink = Color.rgb(238, 238, 230);
                this.muted = Color.rgb(154, 163, 160);
                this.accent = Color.rgb(127, 191, 165);
                this.paper = Color.rgb(20, 24, 26);
                this.card = Color.rgb(31, 37, 39);
            } else {
                this.ink = Color.rgb(38, 48, 44);
                this.muted = Color.rgb(108, 116, 109);
                this.accent = Color.rgb(49, 95, 82);
                this.paper = Color.rgb(244, 243, 238);
                this.card = Color.WHITE;
            }
        }
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<AppEntry> apps = new ArrayList<>();
    private final LruCache<String, Bitmap> icons = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };
    private SharedPreferences prefs;
    private Palette palette;
    private LinearLayout sections;
    private LinearLayout chips;
    private EditText search;
    private TextView subtitle;
    private ScrollView scroller;
    private int selectableBackground;
    private String selected = ALL;
    private volatile boolean loading;
    private boolean pendingSort;
    private boolean receiverRegistered;

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("M月d日 E HH:mm", Locale.CHINA);

    private final Runnable clock = new Runnable() {
        @Override public void run() {
            updateSubtitle();
            handler.postDelayed(this, 30000);
        }
    };

    private final Runnable searchRender = new Runnable() {
        @Override public void run() {
            render(false);
        }
    };

    private final Runnable packageRender = new Runnable() {
        @Override public void run() {
            loadApps();
        }
    };

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            icons.evictAll();
            handler.removeCallbacks(packageRender);
            handler.postDelayed(packageRender, PACKAGE_RELOAD_DELAY_MS);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("layout", MODE_PRIVATE);
        palette = new Palette((getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES);
        applySystemBars();
        buildUi();
        loadApps();
        registerPackageReceiver();
    }

    @Override protected void onResume() {
        super.onResume();
        handler.removeCallbacks(clock);
        handler.post(clock);
        if (pendingSort) {
            pendingSort = false;
            render(true);
        }
    }

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(clock);
        handler.removeCallbacks(searchRender);
    }

    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_RUNNING_LOW) icons.evictAll();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (receiverRegistered) {
            try {
                unregisterReceiver(packageReceiver);
            } catch (RuntimeException ignored) {
                // Already gone; nothing to clean up.
            }
            receiverRegistered = false;
        }
    }

    @Override public void onBackPressed() {
        if (!selected.equals(ALL) || search.getText().length() > 0) {
            selected = ALL;
            search.setText("");
            hideKeyboard();
            render(false);
            return;
        }
        // A home screen must not finish on back; stay put instead of exiting.
        toast("已经在桌面上了");
    }

    private void applySystemBars() {
        int flags = palette.dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        getWindow().getDecorView().setSystemUiVisibility(flags);
        getWindow().setStatusBarColor(palette.paper);
        getWindow().setNavigationBarColor(palette.paper);
    }

    private void registerPackageReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_PACKAGE_ADDED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_REPLACED);
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        filter.addDataScheme("package");
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(packageReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(packageReceiver, filter);
            }
            receiverRegistered = true;
        } catch (RuntimeException ignored) {
            // Receiver is an optimisation only; a failed registration must not break the home screen.
        }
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

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void updateSubtitle() {
        if (subtitle == null) return;
        subtitle.setText(dateFormat.format(new Date()) + "  ·  " + apps.size() + " 个应用已归位");
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(palette.paper);
        root.setPadding(dp(18), dp(14), dp(18), 0);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            int left;
            int top;
            int right;
            int bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                left = bars.left;
                top = bars.top;
                right = bars.right;
                bottom = bars.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
            }
            view.setPadding(dp(18) + left, dp(14) + top, dp(18) + right, bottom);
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
        TextView title = text("归位", 30, palette.ink);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        heading.addView(title);
        subtitle = text("", 12, palette.muted);
        heading.addView(subtitle);

        Button home = new Button(this);
        home.setText("设为默认桌面");
        home.setTextSize(12);
        home.setTextColor(palette.dark ? palette.paper : Color.WHITE);
        home.setAllCaps(false);
        home.setBackground(rounded(palette.accent, 18));
        home.setOnClickListener(v -> showDefaultHomeDialog());
        header.addView(home, new LinearLayout.LayoutParams(-2, dp(42)));

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(searchRow, new LinearLayout.LayoutParams(-1, dp(52)));
        search = new EditText(this);
        search.setHint("搜索应用");
        search.setTextSize(14);
        search.setTextColor(palette.ink);
        search.setHintTextColor(palette.muted);
        search.setSingleLine(true);
        search.setPadding(dp(16), 0, dp(16), 0);
        search.setBackground(rounded(palette.card, 16));
        searchRow.addView(search, new LinearLayout.LayoutParams(0, dp(46), 1));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                handler.removeCallbacks(searchRender);
                handler.postDelayed(searchRender, SEARCH_DEBOUNCE_MS);
            }
        });

        TextView tidy = text("整理", 14, palette.accent);
        tidy.setGravity(Gravity.CENTER);
        tidy.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        tidy.setOnClickListener(v -> {
            selected = ALL;
            search.setText("");
            hideKeyboard();
            loadApps();
            toast("重新读取应用并按使用次数排序");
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

        scroller = new ScrollView(this);
        scroller.setFillViewport(true);
        scroller.setClipToPadding(false);
        sections = new LinearLayout(this);
        sections.setOrientation(LinearLayout.VERTICAL);
        sections.setPadding(0, dp(2), 0, dp(28));
        scroller.addView(sections, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroller, new LinearLayout.LayoutParams(-1, 0, 1));
        renderChips();
    }

    private void renderChips() {
        chips.removeAllViews();
        addChip(ALL);
        for (String category : CategoryRules.CATEGORIES) addChip(category);
    }

    private void addChip(String category) {
        boolean active = selected.equals(category);
        TextView chip = text(category, 13, active ? Color.WHITE : palette.muted);
        chip.setGravity(Gravity.CENTER);
        chip.setBackground(rounded(active ? palette.accent : palette.card, 16));
        chip.setOnClickListener(v -> {
            selected = category;
            render(false);
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(62), dp(32));
        params.rightMargin = dp(8);
        chips.addView(chip, params);
    }

    private int columnCount() {
        int available = getResources().getDisplayMetrics().widthPixels - dp(56);
        int cell = dp(74);
        int columns = Math.max(3, Math.min(6, available / Math.max(cell, 1)));
        return columns;
    }

    private void render(boolean keepScroll) {
        if (sections == null || chips == null) return;
        int scrollY = keepScroll && scroller != null ? scroller.getScrollY() : 0;
        renderChips();
        sections.removeAllViews();
        String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        Map<String, List<AppEntry>> groups = new LinkedHashMap<>();
        for (String category : CategoryRules.CATEGORIES) groups.put(category, new ArrayList<>());
        for (AppEntry app : apps) {
            if (!ALL.equals(selected) && !selected.equals(app.category)) continue;
            String searchable = (app.label + " " + app.packageName).toLowerCase(Locale.ROOT);
            if (!query.isEmpty() && !searchable.contains(query)) continue;
            List<AppEntry> bucket = groups.get(app.category);
            if (bucket == null) bucket = groups.get("其他");
            if (bucket != null) bucket.add(app);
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
            TextView empty = text(apps.isEmpty() ? "正在读取应用…" : "没有找到匹配的应用", 15, palette.muted);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(80), 0, dp(80));
            sections.addView(empty, new LinearLayout.LayoutParams(-1, -2));
        }
        TextView hint = text("长按图标可改分类 · 点“整理”重读应用列表", 12, palette.muted);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(8), 0, dp(20));
        sections.addView(hint);
        updateSubtitle();
        if (scrollY > 0 && scroller != null) {
            final int target = scrollY;
            scroller.post(() -> scroller.scrollTo(0, target));
        }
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
        card.setBackground(rounded(palette.card, 22));
        card.setElevation(dp(1));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.bottomMargin = dp(14);
        card.setLayoutParams(cardParams);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setPadding(dp(6), 0, dp(6), dp(5));
        card.addView(heading, new LinearLayout.LayoutParams(-1, dp(34)));
        TextView name = text(category, 17, palette.ink);
        name.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        heading.addView(name, new LinearLayout.LayoutParams(0, -1, 1));
        heading.addView(text(entries.size() + " 个", 12, palette.muted));

        GridLayout grid = new GridLayout(this);
        int columns = columnCount();
        grid.setColumnCount(columns);
        grid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
        card.addView(grid, new LinearLayout.LayoutParams(-1, -2));
        int itemWidth = (getResources().getDisplayMetrics().widthPixels - dp(56)) / columns;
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
        item.setBackgroundResource(selectableBackground());
        item.setContentDescription(app.label + "，" + app.category);

        ImageView icon = new ImageView(this);
        Bitmap bitmap = iconOf(app);
        if (bitmap != null) {
            icon.setImageBitmap(bitmap);
        } else {
            icon.setImageDrawable(getPackageManager().getDefaultActivityIcon());
        }
        icon.setContentDescription(app.label);
        item.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView label = text(app.label, 12, palette.ink);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setPadding(dp(2), dp(6), dp(2), 0);
        item.addView(label, new LinearLayout.LayoutParams(-1, dp(24)));

        item.setOnClickListener(v -> launch(app));
        item.setOnLongClickListener(v -> {
            showMoveDialog(app);
            return true;
        });
        return item;
    }

    private int selectableBackground() {
        if (selectableBackground == 0) {
            TypedValue value = new TypedValue();
            getTheme().resolveAttribute(android.R.attr.selectableItemBackground, value, true);
            selectableBackground = value.resourceId;
        }
        return selectableBackground;
    }

    private Bitmap iconOf(AppEntry app) {
        Bitmap cached = icons.get(app.component);
        if (cached != null) return cached;
        try {
            ComponentName component = ComponentName.unflattenFromString(app.component);
            Drawable drawable = getPackageManager().getActivityIcon(component);
            if (drawable == null) return null;
            int size = dp(48);
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            drawable.setBounds(0, 0, size, size);
            drawable.draw(canvas);
            icons.put(app.component, bitmap);
            return bitmap;
        } catch (Exception error) {
            // Missing or disabled package: fall back to the system icon.
            return null;
        }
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
                    int androidCategory = info.activityInfo.applicationInfo == null
                            ? -1 : info.activityInfo.applicationInfo.category;
                    String category = CategoryRules.isValid(manual) ? manual
                            : CategoryRules.detect(pkg, label, androidCategory);
                    int launches = prefs.getInt("launch_" + component, 0);
                    loaded.add(new AppEntry(component, pkg, info.activityInfo.name,
                            label, category, launches));
                }
            } catch (RuntimeException error) {
                failure = error.getClass().getSimpleName() + ": " + error.getMessage();
            }
            final List<AppEntry> result = loaded;
            final String errorMessage = failure;
            final boolean keepOld = result.isEmpty() && failure != null;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                loading = false;
                if (keepOld && !apps.isEmpty()) {
                    Toast.makeText(this, "刷新应用列表失败，先保留原来的", Toast.LENGTH_SHORT).show();
                    return;
                }
                apps.clear();
                apps.addAll(result);
                render(false);
                if (errorMessage != null) {
                    Toast.makeText(this, "读取应用失败：" + errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        }, "app-loader").start();
    }

    private void launch(AppEntry app) {
        ComponentName component = ComponentName.unflattenFromString(app.component);
        if (component == null) {
            toast("这个应用暂时打不开");
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            intent.setComponent(component);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(intent);
        } catch (RuntimeException error) {
            toast("这个应用暂时打不开");
            return;
        }
        app.launches += 1;
        prefs.edit().putInt("launch_" + app.component, app.launches).apply();
        pendingSort = true;
    }

    private void showMoveDialog(AppEntry app) {
        int current = 0;
        for (int i = 0; i < CategoryRules.CATEGORIES.length; i++) {
            if (CategoryRules.CATEGORIES[i].equals(app.category)) current = i;
        }
        new AlertDialog.Builder(this)
                .setTitle(app.label)
                .setSingleChoiceItems(CategoryRules.CATEGORIES, current, (dialog, which) -> {
                    String category = CategoryRules.CATEGORIES[which];
                    app.category = category;
                    prefs.edit().putString("cat_" + app.component, category).apply();
                    dialog.dismiss();
                    render(true);
                    toast("已移到「" + category + "」");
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
            toast("打不开应用详情");
        }
    }

    private void showDefaultHomeDialog() {
        new AlertDialog.Builder(this)
                .setTitle("让归位接管桌面")
                .setMessage("在系统设置里把「归位」设为默认桌面。原来的桌面不会被删除，随时能切回去。")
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
        if (manager != null) {
            manager.hideSoftInputFromWindow(focused.getWindowToken(), 0);
        }
        focused.clearFocus();
    }
}
