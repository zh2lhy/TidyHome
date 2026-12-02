package com.atang.tidyhome;

import android.graphics.drawable.Drawable;

final class AppEntry {
    final String component;
    final String packageName;
    final String className;
    final String label;
    final String category;
    final Drawable icon;
    final int launches;

    AppEntry(String component, String packageName, String className, String label,
             String category, Drawable icon, int launches) {
        this.component = component;
        this.packageName = packageName;
        this.className = className;
        this.label = label;
        this.category = category;
        this.icon = icon;
        this.launches = launches;
    }
}
