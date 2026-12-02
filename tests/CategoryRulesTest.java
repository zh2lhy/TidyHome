package com.atang.tidyhome;

public final class CategoryRulesTest {
    private static int checks;

    public static void main(String[] args) {
        // Social
        expect("社交", "com.tencent.mm", "微信", -1);
        expect("社交", "com.tencent.mobileqq", "QQ", -1);
        expect("社交", "com.sina.weibo", "微博", -1);
        expect("社交", "com.xingin.xhs", "小红书", -1);
        expect("社交", "com.android.contacts", "Contacts", -1);
        expect("社交", "com.douban.frodo", "豆瓣", -1);
        // Media
        expect("影音", "tv.danmaku.bili", "哔哩哔哩", -1);
        expect("影音", "com.google.android.youtube", "YouTube", 2);
        expect("影音", "com.ss.android.ugc.aweme", "抖音", -1);
        expect("影音", "com.netease.cloudmusic", "网易云音乐", -1);
        expect("影音", "com.spotify.music", "Spotify", -1);
        expect("影音", "com.tencent.qqlive", "腾讯视频", -1);
        // Games
        expect("游戏", "com.tencent.tmgp.sgame", "王者荣耀", -1);
        expect("游戏", "example.unknown", "Unknown", 0);
        expect("游戏", "com.valvesoftware.android.steam.community", "Steam", -1);
        // Study
        expect("学习", "com.duolingo", "Duolingo", -1);
        expect("学习", "com.youdao.dict", "有道词典", -1);
        expect("学习", "com.chaoxing.mobile", "学习通", -1);
        expect("学习", "org.coursera.android", "Coursera", -1);
        // Reading
        expect("阅读", "com.tencent.weread", "微信读书", -1);
        expect("阅读", "com.dragon.read", "番茄小说", -1);
        expect("阅读", "com.zhihu.android", "知乎", -1);
        expect("阅读", "com.amazon.kindle", "Kindle", -1);
        // News
        expect("新闻", "com.ss.android.article.news", "今日头条", -1);
        expect("新闻", "com.netease.newsreader", "网易新闻", -1);
        expect("新闻", "example.unknown", "Unknown", 5);
        // Shopping
        expect("购物", "com.taobao.taobao", "淘宝", -1);
        expect("购物", "com.jingdong.app.mall", "京东", -1);
        expect("购物", "com.xunmeng.pinduoduo", "拼多多", -1);
        expect("购物", "com.taobao.idlefish", "闲鱼", -1);
        // Life services
        expect("生活", "com.sankuai.meituan", "美团", -1);
        expect("生活", "me.ele", "饿了么", -1);
        expect("生活", "com.cainiao.wireless", "菜鸟", -1);
        // Travel
        expect("出行", "com.autonavi.minimap", "高德地图", -1);
        expect("出行", "com.MobileTicket", "铁路12306", -1);
        expect("出行", "ctrip.android.view", "携程旅行", -1);
        expect("出行", "com.google.android.apps.maps", "Maps", 6);
        expect("出行", "com.ubercab", "Uber", -1);
        // Work
        expect("办公", "com.alibaba.android.rimet", "钉钉", -1);
        expect("办公", "com.ss.android.lark", "飞书", -1);
        expect("办公", "cn.wps.moffice_eng", "WPS Office", -1);
        expect("办公", "com.google.android.gm", "Gmail", -1);
        expect("办公", "com.tencent.wemeet.app", "腾讯会议", -1);
        // Finance
        expect("金融", "com.eg.android.AlipayGphone", "支付宝", -1);
        expect("金融", "com.cmbchina.ccd.pluto.cmbActivity", "招商银行", -1);
        expect("金融", "com.hexin.plat.android", "同花顺", -1);
        // Photography
        expect("摄影", "com.android.camera2", "Camera", -1);
        expect("摄影", "com.mt.mtxx.mtxx", "美图秀秀", -1);
        expect("摄影", "com.lemon.lv", "剪映", -1);
        expect("摄影", "com.google.android.apps.photos", "Photos", -1);
        // Tools
        expect("工具", "com.android.settings", "Settings", -1);
        expect("工具", "com.quark.browser", "夸克", -1);
        expect("工具", "com.baidu.netdisk", "百度网盘", -1);
        expect("工具", "com.android.chrome", "Chrome", -1);
        // Fallbacks and traps
        expect("其他", "example.unknown", "Unknown", -1);
        expect("其他", null, null, -1);
        expect("其他", "com.example.threads", "Threads", -1);
        expect("其他", "com.example.gamestop", "GameStop", -1);

        if (CategoryRules.CATEGORIES.length != 14) {
            throw new AssertionError("expected 14 categories, got " + CategoryRules.CATEGORIES.length);
        }
        for (String category : CategoryRules.CATEGORIES) {
            if (!CategoryRules.isValid(category)) {
                throw new AssertionError("category rejected: " + category);
            }
        }
        if (CategoryRules.isValid("不存在")) throw new AssertionError("invalid category accepted");
        System.out.println("CategoryRulesTest: " + checks + " checks passed");
    }

    private static void expect(String expected, String pkg, String label, int category) {
        String actual = CategoryRules.detect(pkg, label, category);
        checks++;
        if (!expected.equals(actual)) {
            throw new AssertionError(pkg + ": expected " + expected + ", got " + actual);
        }
    }
}
