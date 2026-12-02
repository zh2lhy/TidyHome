package com.atang.tidyhome;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Package/label heuristics kept separate so they are easy to test and extend. */
final class CategoryRules {
    static final String[] CATEGORIES = {
            "社交", "影音", "游戏", "学习", "阅读", "新闻", "购物",
            "生活", "出行", "办公", "金融", "摄影", "工具", "其他"
    };

    /** Longest package prefix wins, so a specific app beats its vendor family. */
    private static final Map<String, String> PACKAGE_GROUPS = new LinkedHashMap<>();

    private static final String[][] PACKAGE_LISTS = {
            {"游戏", "com.tencent.tmgp", "com.mihoyo", "com.hoyoverse", "com.supercell",
                    "com.roblox", "com.epicgames", "com.netease.g78n", "com.netease.mkey",
                    "com.mojang.minecraftpe", "com.minitech.miniworld", "com.tencent.ig",
                    "com.happyelements.AndroidAnimal", "com.tgc.sky.android", "com.netease.dwrg",
                    "com.netease.onmyoji", "com.netease.party", "com.activision.callofduty.shooter",
                    "com.gameloft.android", "com.ea.game", "com.innersloth.spacemafia",
                    "com.valvesoftware.android.steam.community"},

            {"阅读", "com.tencent.weread", "com.qq.reader", "com.chaozh.iReaderFree",
                    "com.dragon.read", "com.kmxs.reader", "com.qidian.QDReader", "com.jjwxc.reader",
                    "com.duokan.reader", "com.ophone.reader.ui", "com.kuaikan.comic",
                    "com.tencent.comic", "com.netease.snailread", "com.amazon.kindle",
                    "com.zhihu.android", "com.overdrive.mobile.android.libby", "com.goodreads"},

            {"学习", "com.chaoxing.mobile", "com.chaoxing", "com.zhihuishu", "com.icourse163",
                    "com.youdao.dict", "com.youdao.translator", "com.baidu.translate",
                    "com.baidu.homework", "com.yuantiku.tutor", "com.yuantiku.yuantiku",
                    "com.shanbay.words", "com.jiongji.andriod.card", "com.maimemo.android.momo",
                    "com.kaoyan", "com.fenbi.android.servant", "com.duolingo",
                    "org.coursera.android", "com.udemy.android", "com.khanacademy.android",
                    "com.tencent.edu"},

            {"新闻", "com.ss.android.article.news", "com.tencent.news", "com.netease.newsreader",
                    "com.sina.news", "com.wondertek.paper", "com.android36kr.app", "com.huxiu",
                    "com.google.android.apps.magazines", "flipboard.app", "com.medium.reader"},

            {"办公", "cn.wps.moffice_eng", "com.microsoft.office.officehubrow",
                    "com.microsoft.office.word", "com.microsoft.office.excel",
                    "com.microsoft.office.powerpoint", "com.microsoft.office.outlook",
                    "com.tencent.wework", "com.alibaba.android.rimet", "com.ss.android.lark",
                    "com.tencent.wemeet.app", "us.zoom.videomeetings", "com.tencent.docs",
                    "com.evernote", "com.youdao.note", "notion.id", "com.intsig.camscanner",
                    "com.netease.mail", "com.tencent.androidqqmail", "com.google.android.gm",
                    "com.google.android.calendar", "com.todoist", "com.trello", "com.slack",
                    "com.microsoft.teams", "com.dropbox.android"},

            {"金融", "com.eg.android.AlipayGphone", "com.unionpay", "com.icbc",
                    "com.chinamworld.main", "com.bankcomm.Bankcomm",
                    "com.cmbchina.ccd.pluto.cmbActivity", "com.android.bankabc",
                    "com.boc.bocsoft.mobile.bocmobile", "com.yitong.mbank.psbc",
                    "com.hexin.plat.android", "com.eastmoney.android.berlin", "com.xueqiu.android",
                    "com.mymoney", "com.jd.jrapp", "com.antfortune.wealth"},

            {"社交", "com.tencent.mm", "com.tencent.mobileqq", "com.tencent.tim",
                    "com.sina.weibo", "com.xingin.xhs", "com.immomo.momo", "com.p1.mobile.putong",
                    "com.douban.frodo", "com.hupu.games",
                    "org.telegram.messenger", "com.whatsapp", "com.facebook.katana",
                    "com.facebook.orca", "com.instagram.android", "com.twitter.android",
                    "com.discord", "com.snapchat.android", "jp.naver.line.android",
                    "com.kakao.talk", "com.google.android.apps.messaging", "com.android.mms",
                    "com.android.dialer", "com.android.contacts", "com.android.phone",
                    "com.linkedin.android", "com.vkontakte.android"},

            {"生活", "com.sankuai.meituan", "com.dianping.v1", "me.ele", "com.wudaokou.hippo",
                    "com.yaya.zone", "com.cainiao.wireless", "com.sf.activity", "com.wuba",
                    "com.lianjia.beike", "com.ziroom.ziroomcustomer", "com.xiachufang",
                    "com.taobao.movie.android", "com.sankuai.movie", "com.anjuke.android.app"},

            {"出行", "com.autonavi.minimap", "com.baidu.BaiduMap", "com.tencent.map",
                    "com.google.android.apps.maps", "com.sdu.didi.psnger", "com.jingyao.easybike",
                    "com.MobileTicket", "ctrip.android.view", "com.Qunar", "com.taobao.trip",
                    "com.tongcheng.android", "com.tuniu.app.ui", "com.mfw.roadbook",
                    "com.umetrip.android.msky.app", "com.flightmanager.view", "com.ubercab"},

            {"购物", "com.taobao.taobao", "com.tmall.wireless", "com.jingdong.app.mall",
                    "com.xunmeng.pinduoduo", "com.taobao.idlefish", "com.achievo.vipshop",
                    "com.suning.mobile.ebuy", "com.shizhuang.duapp", "com.alibaba.wireless",
                    "com.amazon.mShop.android.shopping", "com.ebay.mobile", "com.walmart.android",
                    "com.etsy.android"},

            {"影音", "com.ss.android.ugc.aweme", "com.smile.gifmaker", "tv.danmaku.bili",
                    "com.tencent.qqlive", "com.qiyi.video", "com.youku.phone",
                    "com.hunantv.imgo.activity", "com.ss.android.article.video",
                    "com.netease.cloudmusic", "com.tencent.qqmusic", "com.kugou.android",
                    "cn.kuwo.player", "com.ximalaya.ting.android", "com.missevan",
                    "com.tencent.karaoke", "com.duowan.kiwi", "tv.douyu.app",
                    "com.google.android.youtube", "com.spotify.music", "com.netflix.mediaclient",
                    "com.disney.disneyplus", "com.hulu.plus", "tv.twitch.android.app",
                    "com.apple.android.music", "com.soundcloud.android", "com.pandora.android"},

            {"摄影", "com.android.camera", "com.android.camera2", "com.google.android.GoogleCamera",
                    "com.google.android.apps.photos", "com.android.gallery3d", "com.miui.gallery",
                    "com.huawei.photos", "com.coloros.gallery3d", "com.sec.android.gallery3d",
                    "com.mt.mtxx.mtxx", "com.xt.retouch", "com.gorgeous.lite",
                    "com.niksoftware.snapseed", "com.adobe.lrmobile", "com.vsco.cam",
                    "com.lemon.lv", "com.lemon.lvoverseas", "com.picsart.studio"},

            {"工具", "com.android.settings", "com.android.documentsui", "com.android.chrome",
                    "org.mozilla.firefox", "com.microsoft.emmx", "com.quark.browser",
                    "com.UCMobile", "com.tencent.mtt", "com.baidu.searchbox",
                    "com.sohu.inputmethod.sogou", "com.iflytek.inputmethod", "com.baidu.input",
                    "com.google.android.inputmethod.latin", "com.android.calculator2",
                    "com.google.android.deskclock", "com.android.deskclock",
                    "com.android.vending", "com.huawei.appmarket", "com.xiaomi.market",
                    "com.tencent.android.qqdownloader", "com.miui.securitycenter",
                    "com.qihoo.security", "com.tencent.qqpimsecure", "com.baidu.netdisk",
                    "com.alicloud.databox", "com.teslacoilsw.launcher", "com.microsoft.launcher",
                    "com.google.android.apps.nbu.files", "com.android.storagemanager",
                    "com.google.android.apps.wellbeing"}
    };

    private static final Map<String, String[]> WORDS = new LinkedHashMap<>();
    private static final Map<String, String[]> CJK = new LinkedHashMap<>();

    static {
        for (String[] list : PACKAGE_LISTS) {
            String group = list[0];
            for (int i = 1; i < list.length; i++) {
                PACKAGE_GROUPS.put(list[i].toLowerCase(Locale.ROOT), group);
            }
        }
        WORDS.put("游戏", new String[]{"game", "games", "steam", "minecraft"});
        WORDS.put("阅读", new String[]{"reader", "book", "novel", "comic", "manga", "kindle", "goodreads"});
        WORDS.put("学习", new String[]{"study", "learn", "course", "edu", "dictionary", "translate", "duolingo", "coursera", "udemy", "khan"});
        WORDS.put("新闻", new String[]{"news", "rss", "magazine", "flipboard", "medium"});
        WORDS.put("办公", new String[]{"office", "docs", "mail", "gmail", "outlook", "calendar", "note", "notes", "notion", "slack", "teams", "zoom", "todoist", "trello"});
        WORDS.put("金融", new String[]{"bank", "wallet", "finance", "stock", "broker"});
        WORDS.put("社交", new String[]{"wechat", "messenger", "telegram", "discord", "contacts", "dialer", "phone", "mms", "facebook", "instagram", "twitter", "snapchat"});
        WORDS.put("生活", new String[]{"delivery", "meituan", "dianping"});
        WORDS.put("出行", new String[]{"maps", "map", "navigation", "uber", "didi", "ctrip", "qunar", "trip"});
        WORDS.put("购物", new String[]{"shop", "shopping", "mall", "amazon", "ebay", "taobao", "jd"});
        WORDS.put("影音", new String[]{"music", "video", "player", "playerpro", "podcast", "radio", "youtube", "spotify", "netflix", "twitch"});
        WORDS.put("摄影", new String[]{"camera", "gallery", "photos", "photo", "retouch", "vsco", "snapseed", "picsart"});
        WORDS.put("工具", new String[]{"settings", "browser", "chrome", "firefox", "edge", "calculator", "clock", "weather", "launcher", "filemanager", "files", "inputmethod", "keyboard"});

        CJK.put("游戏", new String[]{"游戏", "王者", "原神", "崩坏", "吃鸡", "我的世界", "棋牌", "斗地主", "消消乐", "光遇", "蛋仔", "阴阳师", "和平精英", "金铲铲"});
        CJK.put("阅读", new String[]{"阅读", "读书", "小说", "漫画", "书城", "书架", "追书", "起点", "晋江", "番茄小说", "七猫", "知乎"});
        CJK.put("学习", new String[]{"学习", "课堂", "词典", "翻译", "单词", "背单词", "题库", "作业", "考试", "考研", "课程", "慕课", "公开课", "刷题", "网课", "四六级", "雅思", "托福"});
        CJK.put("新闻", new String[]{"新闻", "资讯", "头条", "日报", "晚报", "财经", "澎湃", "界面"});
        CJK.put("办公", new String[]{"办公", "文档", "表格", "演示", "会议", "邮箱", "邮件", "笔记", "待办", "日程", "日历", "扫描", "钉钉", "飞书", "企业微信", "腾讯会议", "石墨", "印象笔记"});
        CJK.put("金融", new String[]{"银行", "证券", "基金", "股票", "理财", "记账", "支付", "保险", "贷款", "信用卡", "钱包", "云闪付"});
        CJK.put("社交", new String[]{"微信", "微博", "小红书", "QQ", "豆瓣", "陌陌", "探探", "虎扑", "贴吧", "聊天", "通讯", "联系人", "电话", "短信"});
        CJK.put("生活", new String[]{"外卖", "买菜", "生鲜", "快递", "同城", "租房", "家政", "缴费", "营业厅", "电影票", "团购", "点评", "美团", "饿了么", "盒马", "菜鸟", "顺丰", "58同城", "贝壳"});
        CJK.put("出行", new String[]{"地图", "导航", "打车", "出行", "机票", "酒店", "火车", "高铁", "公交", "地铁", "单车", "骑行", "航班", "12306", "携程", "去哪儿", "飞猪", "滴滴", "高德", "百度地图"});
        CJK.put("购物", new String[]{"购物", "商城", "淘宝", "天猫", "京东", "拼多多", "闲鱼", "唯品会", "得物", "苏宁", "亚马逊", "折扣", "优惠券"});
        CJK.put("影音", new String[]{"影视", "视频", "音乐", "电影", "电视", "直播", "短视频", "抖音", "快手", "哔哩", "爱奇艺", "优酷", "芒果", "网易云", "QQ音乐", "酷狗", "喜马拉雅", "播客", "收音机", "动漫", "番剧"});
        CJK.put("摄影", new String[]{"相机", "相册", "修图", "滤镜", "拼图", "证件照", "拍照", "美颜", "剪辑", "视频编辑", "图库"});
        CJK.put("工具", new String[]{"工具", "设置", "文件", "浏览器", "输入法", "计算器", "时钟", "天气", "应用商店", "商店", "安全", "清理", "管家", "网盘", "云盘", "传输", "换机", "录音", "录屏", "截屏", "指南针", "遥控", "主题", "桌面", "启动器"});
    }

    private CategoryRules() {}

    static String detect(String packageName, String label, int androidCategory) {
        String pkg = safe(packageName).toLowerCase(Locale.ROOT);
        String name = safe(label).toLowerCase(Locale.ROOT);
        String text = pkg + " " + name;

        String known = byPackage(pkg);
        if (known != null) return known;

        for (Map.Entry<String, String[]> rule : CJK.entrySet()) {
            for (String needle : rule.getValue()) {
                if (name.contains(needle.toLowerCase(Locale.ROOT))) return rule.getKey();
            }
        }
        Set<String> tokens = tokens(text);
        for (Map.Entry<String, String[]> rule : WORDS.entrySet()) {
            if (hit(tokens, rule.getValue())) return rule.getKey();
        }

        // The system declaration is a decent hint when nothing else matched.
        if (androidCategory == 0) return "游戏";
        if (androidCategory == 1 || androidCategory == 2 || androidCategory == 3) return "影音";
        if (androidCategory == 4) return "社交";
        if (androidCategory == 5) return "新闻";
        if (androidCategory == 6) return "出行";
        if (androidCategory == 7) return "办公";
        if (androidCategory == 8) return "工具";
        return "其他";
    }

    static boolean isValid(String category) {
        for (String value : CATEGORIES) {
            if (value.equals(category)) return true;
        }
        return false;
    }

    private static String byPackage(String pkg) {
        if (pkg.isEmpty()) return null;
        String best = null;
        int bestLength = 0;
        for (Map.Entry<String, String> entry : PACKAGE_GROUPS.entrySet()) {
            String prefix = entry.getKey();
            if (pkg.equals(prefix) || pkg.startsWith(prefix + ".")) {
                if (prefix.length() > bestLength) {
                    bestLength = prefix.length();
                    best = entry.getValue();
                }
            }
        }
        return best;
    }

    private static Set<String> tokens(String text) {
        Set<String> tokens = new HashSet<>();
        for (String part : text.split("[^a-z0-9]+")) {
            if (!part.isEmpty()) tokens.add(part);
        }
        return tokens;
    }

    /** Whole-token match; a numeric suffix such as camera2 also counts. */
    private static boolean hit(Set<String> tokens, String[] words) {
        for (String raw : words) {
            String word = raw.toLowerCase(Locale.ROOT);
            if (tokens.contains(word)) return true;
            for (String token : tokens) {
                if (token.length() > word.length() && token.startsWith(word)
                        && Character.isDigit(token.charAt(word.length()))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
