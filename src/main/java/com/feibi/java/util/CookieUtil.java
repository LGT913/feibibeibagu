package com.feibi.java.util;

import com.feibi.java.common.Constants;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 游客错题集 Cookie 工具
 * 游客未登录，错题集以题目ID列表形式保存在浏览器 Cookie 中
 * Cookie 设置 HttpOnly 防止 JS 读取，SameSite=Lax 防止 CSRF
 */
@Component
public class CookieUtil {

    @Value("${feibi.wrong-book-cookie-max-age}")
    private int maxAge;

    /**
     * 从请求中读取错题ID集合
     */
    public Set<Long> getWrongBookIds(HttpServletRequest request) {
        Set<Long> ids = new LinkedHashSet<>();
        Cookie cookie = findCookie(request, Constants.WRONG_BOOK_COOKIE);
        if (cookie == null || cookie.getValue() == null || cookie.getValue().isEmpty()) {
            return ids;
        }
        String value = java.net.URLDecoder.decode(cookie.getValue(), StandardCharsets.UTF_8);
        for (String part : value.split(Constants.WRONG_BOOK_SEPARATOR)) {
            try {
                Long id = Long.parseLong(part.trim());
                if (id > 0) {
                    ids.add(id);
                }
            } catch (NumberFormatException ignored) {
                // 非法字符忽略，保证健壮性
            }
        }
        return ids;
    }

    /**
     * 将错题ID集合写入 Cookie
     * 限制最大长度，防止 Cookie 超限
     */
    public void writeWrongBookCookie(HttpServletResponse response, Set<Long> ids) {
        List<Long> limited = new ArrayList<>(ids);
        // 限制最大数量，防止 Cookie 超长
        if (limited.size() > Constants.WRONG_BOOK_MAX_SIZE) {
            limited = limited.subList(0, Constants.WRONG_BOOK_MAX_SIZE);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < limited.size(); i++) {
            if (i > 0) {
                sb.append(Constants.WRONG_BOOK_SEPARATOR);
            }
            sb.append(limited.get(i));
        }
        String value = URLEncoder.encode(sb.toString(), StandardCharsets.UTF_8);
        // 使用 addHeader 统一设置 Cookie 所有属性（包括 SameSite），避免与 addCookie 重复
        response.addHeader("Set-Cookie",
                Constants.WRONG_BOOK_COOKIE + "=" + value
                        + "; Path=/; HttpOnly; SameSite=Lax; Max-Age=" + maxAge);
    }

    /**
     * 清空错题集 Cookie
     */
    public void clearWrongBookCookie(HttpServletResponse response) {
        // 使用 addHeader 统一设置，避免与 addCookie 重复
        response.addHeader("Set-Cookie",
                Constants.WRONG_BOOK_COOKIE + "=; Path=/; HttpOnly; SameSite=Lax; Max-Age=0");
    }

    private Cookie findCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie;
            }
        }
        return null;
    }
}
