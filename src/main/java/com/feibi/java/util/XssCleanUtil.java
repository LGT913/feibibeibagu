package com.feibi.java.util;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

/**
 * XSS 清洗工具
 * 使用 Jsoup 清理用户输入中的 HTML/JS 脚本，防止 XSS 攻击
 * 题目内容、答案等富文本以外的字段统一使用纯文本清洗
 */
public final class XssCleanUtil {

    private XssCleanUtil() {}

    /**
     * 清洗为纯文本（去除所有 HTML 标签与脚本）
     * 适用于题目、分类名、用户名等纯文本字段
     */
    public static String clean(String value) {
        if (value == null) {
            return null;
        }
        // Safelist.none() 移除所有标签，仅保留转义后的纯文本
        return Jsoup.clean(value, Safelist.none()).trim();
    }

    /**
     * 清洗但不改变基本格式（保留换行）
     */
    public static String cleanText(String value) {
        if (value == null) {
            return null;
        }
        // 先去除危险脚本，保留换行符
        String cleaned = Jsoup.clean(value, Safelist.none());
        // 将 &amp; &lt; &gt; 还原为可读字符，便于展示
        return cleaned.replace("&#39;", "'")
                       .replace("&quot;", "\"")
                       .trim();
    }
}
