package com.atang.tidyhome;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Package/label heuristics kept separate so they are easy to test and extend. */
final class CategoryRules {
    static final String[] CATEGORIES = {"社交", "影音", "学习", "购物", "游戏", "工具", "其他"};

    // Whole package prefixes for apps whose category is well known.
    private static final String[] GAME_PACKAGES = {
            "com.tencent.tmgp", "com.mihoyo", "com.hoyoverse", "com.supercell",
            "com.roblox", "com.epicgames", "com.netease.g78n", "com.netease.mkey"
    };
    private static final String[] SOCIAL_PACKAGES = {
            "com.tencent.mm", "com.tencent.mobileqq", "com.tencent.tim", "com.sina.weibo",
            "com.xingin.xhs", "org.telegram.messenger", "com.whatsapp", "com.discord",
            "com.instagram.android", "com.facebook.katana", "com.twitter.android",
            "com.snapchat.android", "jp.naver.line.android", "com.kakao.talk"
    };
    private static final String[] STUDY_PACKAGES = {
            "com.duolingo", "com.youdao", "com.chaoxing", "com.xuetangx", "com.zhihu.android",
            "com.amazon.kindle", "org.coursera.android", "com.udemy.android",
            "com.tencent.edu", "com.baidu.homework"
    };
    private static final String[] SHOPPING_PACKAGES = {
            "com.taobao", "com.tmall", "com.jingdong", "com.xunmeng.pinduoduo",
            "com.taobao.idlefish", "com.sankuai.meituan", "me.ele", "com.amazon.mShop",
            "com.vipshop", "com.suning.mobile"
    };
    private static final String[] MEDIA_PACKAGES = {
            "com.ss.android.ugc.aweme", "com.smile.gifmaker", "tv.danmaku.bili",
            "com.qiyi.video", "com.youku.phone", "com.google.android.youtube",
            "com.spotify.music", "com.netflix.mediaclient", "com.tencent.qqmusic",
            "com.netease.cloudmusic", "com.kugou.android", "com.ximalaya.ting.android"
    };
    private static final String[] TOOL_PACKAGES = {
            "com.alipay", "com.autonavi", "com.baidu.BaiduMap", "com.tencent.wework",
            "cn.wps.moffice", "com.microsoft.office", "com.google.android.gm",
            "com.android.settings", "com.android.camera", "com.android.chrome",
            "com.quark.browser", "com.UCMobile", "com.MobileTicket", "com.android.vending",
            "com.alibaba.android.rimet", "com.ss.android.lark", "com.tencent.wework",
            "com.tencent.androidqqmail", "com.eg.android.AlipayGphone"
    };

    private static final String[] GAME_WORDS = {"game", "games"};
    private static final String[] SOCIAL_WORDS = {"wechat", "messenger", "telegram", "discord", "contacts", "dialer", "phone", "mms"};
    private static final String[] STUDY_WORDS = {"study", "learn", "course", "edu", "dictionary", "translate", "reader", "book", "kindle"};
    private static final String[] SHOPPING_WORDS = {"shopping", "shop", "store", "mall"};
    private static final String[] MEDIA_WORDS = {"music", "video", "player", "podcast", "radio", "gallery", "photo"};
    private static final String[] TOOL_WORDS = {"office", "calendar", "clock", "calculator", "settings", "browser", "camera", "files", "filemanager", "mail", "weather", "vending"};

    private CategoryRules() {}

    static String detect(String packageName, String label, int androidCategory) {
        String pkg = safe(packageName).toLowerCase(Locale.ROOT);
        String name = safe(label).toLowerCase(Locale.ROOT);
        String text = pkg + " " + name;

        if (androidCategory == 0) return "游戏";
        if (matches(pkg, GAME_PACKAGES) || hasWord(text, GAME_WORDS) || hasCjk(text, "游戏", "王者", "原神", "崩坏", "吃鸡", "我的世界", "棋牌")) {
            return "游戏";
        }
        if (matches(pkg, SOCIAL_PACKAGES) || hasWord(text, SOCIAL_WORDS)
                || hasCjk(text, "微信", "微博", "小红书", "QQ", "联系人", "电话", "短信", "社交")) {
            return "社交";
        }
        if (matches(pkg, STUDY_PACKAGES) || hasWord(text, STUDY_WORDS)
                || hasCjk(text, "学习", "课堂", "词典", "翻译", "阅读", "知乎", "单词", "慕课", "题库", "作业")) {
            return "学习";
        }
        if (matches(pkg, SHOPPING_PACKAGES) || hasWord(text, SHOPPING_WORDS)
                || hasCjk(text, "淘宝", "京东", "拼多多", "购物", "商城", "闲鱼", "美团", "饿了么", "唯品会", "苏宁")) {
            return "购物";
        }
        if (matches(pkg, MEDIA_PACKAGES) || hasWord(text, MEDIA_WORDS)
                || hasCjk(text, "抖音", "快手", "哔哩", "音乐", "视频", "相册", "影院", "直播", "播客", "喜马拉雅")) {
            return "影音";
        }
        if (matches(pkg, TOOL_PACKAGES) || hasWord(text, TOOL_WORDS)
                || hasCjk(text, "地图", "浏览器", "文件", "日历", "时钟", "计算器", "设置",
                "相机", "应用商店", "支付宝", "高德", "输入法", "天气", "银行")) {
            return "工具";
        }
        if (androidCategory == 4) return "社交";
        if (androidCategory == 1 || androidCategory == 2 || androidCategory == 3) return "影音";
        if (androidCategory == 5) return "学习";
        if (androidCategory == 6 || androidCategory == 7) return "工具";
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

    private static boolean matches(String pkg, String[] prefixes) {
        for (String prefix : prefixes) {
            String lower = prefix.toLowerCase(Locale.ROOT);
            if (pkg.equals(lower) || pkg.startsWith(lower + ".")) return true;
        }
        return false;
    }

    /**
     * Word match that ignores substring accidents: "read" must not fire on "threads".
     * Package segments and label words are compared as whole tokens, with a prefix
     * allowance only for segment names such as camera2 or files.
     */
    private static boolean hasWord(String text, String[] words) {
        Set<String> tokens = new HashSet<>();
        for (String part : text.split("[^a-z0-9]+")) {
            if (!part.isEmpty()) tokens.add(part);
        }
        for (String raw : words) {
            String word = raw.toLowerCase(Locale.ROOT);
            if (tokens.contains(word)) return true;
            for (String token : tokens) {
                if (token.length() > word.length() && token.startsWith(word)) {
                    // camera2, files2, settingshelper and similar suffixed variants.
                    if (Character.isDigit(token.charAt(word.length()))) return true;
                }
            }
        }
        return false;
    }

    private static boolean hasCjk(String text, String... needles) {
        for (String needle : needles) {
            if (text.contains(needle.toLowerCase(Locale.ROOT))) return true;
        }
        return false;
    }
}
