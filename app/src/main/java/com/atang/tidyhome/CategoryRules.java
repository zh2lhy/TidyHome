package com.atang.tidyhome;

import java.util.Locale;

/** Package/label heuristics kept separate so they are easy to test and extend. */
final class CategoryRules {
    static final String[] CATEGORIES = {"社交", "影音", "学习", "购物", "游戏", "工具", "其他"};

    private CategoryRules() {}

    static String detect(String packageName, String label, int androidCategory) {
        // ApplicationInfo category values: GAME=0, AUDIO=1, VIDEO=2, IMAGE=3,
        // SOCIAL=4, NEWS=5, MAPS=6, PRODUCTIVITY=7.
        if (androidCategory == 0) return "游戏";
        if (androidCategory == 4) return "社交";
        if (androidCategory == 1 || androidCategory == 2 || androidCategory == 3) return "影音";

        String text = (safe(packageName) + " " + safe(label)).toLowerCase(Locale.ROOT);
        if (has(text, "tencent.tmgp", "mihoyo", "hoyoverse", "supercell", "roblox", "game", "游戏")) return "游戏";
        if (has(text, "com.tencent.mm", "com.tencent.mobileqq", "com.tencent.tim", "wechat",
                "weibo", "xingin.xhs", "discord", "telegram", "whatsapp", "messenger",
                "contacts", "dialer", "com.android.phone", "社交", "微信", "联系人", "电话")) return "社交";
        if (has(text, "duolingo", "youdao", "study", "learn", "course", "edu.", "dictionary",
                "translate", "read", "book", "学习", "课堂", "阅读", "词典", "翻译")) return "学习";
        if (has(text, "taobao", "tmall", "com.jd.", "pinduoduo", "xianyu", "meituan", "ele.me",
                "amazon", "shopping", "淘宝", "京东", "拼多多", "购物", "商城")) return "购物";
        if (has(text, "douyin", "aweme", "kuaishou", "bili", "iqiyi", "youku", "music",
                "video", "player", "youtube", "spotify", "tiktok", "gallery", "photo", "影音",
                "哔哩", "音乐", "视频", "相册", "影院")) return "影音";
        if (has(text, "alipay", "amap", "baidumap", "maps", "wps", "office", "mail", "calendar",
                "clock", "calculator", "settings", "file", "browser", "chrome", "inputmethod",
                "camera", "vending", "play store", "工具", "地图", "浏览器", "文件", "日历",
                "时钟", "计算器", "设置", "相机", "应用商店")) return "工具";
        if (androidCategory == 5 || androidCategory == 6 || androidCategory == 7) return "工具";
        return "其他";
    }

    static boolean isValid(String category) {
        for (String value : CATEGORIES) {
            if (value.equals(category)) return true;
        }
        return false;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static boolean has(String text, String... needles) {
        for (String needle : needles) {
            if (text.contains(needle)) return true;
        }
        return false;
    }
}
