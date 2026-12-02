package com.atang.tidyhome;

/** One launchable app. Category and launch count are mutable while the process runs. */
final class AppEntry {
    final String component;
    final String packageName;
    final String className;
    final String label;
    String category;
    int launches;

    AppEntry(String component, String packageName, String className, String label,
             String category, int launches) {
        this.component = component;
        this.packageName = packageName;
        this.className = className;
        this.label = label;
        this.category = category;
        this.launches = launches;
    }
}
