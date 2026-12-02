package com.atang.tidyhome;

public final class CategoryRulesTest {
    private static int checks;

    public static void main(String[] args) {
        expect("社交", "com.tencent.mm", "微信", -1);
        expect("社交", "com.android.contacts", "Contacts", -1);
        expect("影音", "tv.danmaku.bili", "哔哩哔哩", -1);
        expect("影音", "com.google.android.youtube", "YouTube", 2);
        expect("学习", "com.duolingo", "Duolingo", -1);
        expect("学习", "com.youdao.dict", "有道词典", -1);
        expect("购物", "com.taobao.taobao", "淘宝", -1);
        expect("购物", "com.jingdong.app.mall", "京东", -1);
        expect("游戏", "com.tencent.tmgp.sgame", "王者荣耀", -1);
        expect("游戏", "example.unknown", "Unknown", 0);
        expect("工具", "com.android.settings", "Settings", -1);
        expect("工具", "com.android.camera2", "Camera", -1);
        expect("工具", "com.google.android.apps.maps", "Maps", 6);
        expect("其他", "example.unknown", "Unknown", -1);
        expect("其他", null, null, -1);
        // Short-token accidents must not fire: "threads" contains "read".
        expect("其他", "com.example.threads", "Threads", -1);
        expect("工具", "com.alibaba.android.rimet", "钉钉", -1);
        expect("影音", "com.ss.android.ugc.aweme", "抖音", -1);
        expect("学习", "com.zhihu.android", "知乎", -1);
        expect("工具", "com.eg.android.AlipayGphone", "支付宝", -1);
        if (CategoryRules.isValid("不存在")) throw new AssertionError("invalid category accepted");
        if (!CategoryRules.isValid("工具")) throw new AssertionError("valid category rejected");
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
