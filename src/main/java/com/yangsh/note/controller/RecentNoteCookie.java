package com.yangsh.note.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 最近预览笔记 Cookie。
 * 仅保存笔记 ID，最多 5 个，最新在前；会话级 Cookie，浏览器关闭后失效。
 */
@Component
public class RecentNoteCookie {

    static final String COOKIE_NAME = "recentNotes";
    static final int MAX_SIZE = 5;

    public List<Long> read(HttpServletRequest request) {
        if (request == null || request.getCookies() == null) {
            return new ArrayList<>();
        }
        for (Cookie cookie : request.getCookies()) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                return parse(cookie.getValue());
            }
        }
        return new ArrayList<>();
    }

    public void write(HttpServletResponse response, List<Long> ids) {
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, serialize(ids))
                .path("/")
                .httpOnly(true)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /** 去重后将指定笔记置顶，并截断到最多 5 条。 */
    public List<Long> push(List<Long> ids, Long id) {
        LinkedHashSet<Long> set = new LinkedHashSet<>();
        if (id != null) {
            set.add(id);
        }
        if (ids != null) {
            set.addAll(ids);
        }
        List<Long> result = new ArrayList<>(set);
        if (result.size() > MAX_SIZE) {
            return new ArrayList<>(result.subList(0, MAX_SIZE));
        }
        return result;
    }

    /** 清空最近预览：将会话 Cookie 置为立即过期。 */
    public void clear(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, "")
                .path("/")
                .httpOnly(true)
                .sameSite("Lax")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    /** 从最近预览中移除指定笔记。 */
    public List<Long> remove(List<Long> ids, Long id) {
        List<Long> result = new ArrayList<>();
        if (ids == null) {
            return result;
        }
        for (Long value : ids) {
            if (value != null && !value.equals(id)) {
                result.add(value);
            }
        }
        return result;
    }

    List<Long> parse(String value) {
        List<Long> result = new ArrayList<>();
        if (value == null || value.trim().isEmpty()) {
            return result;
        }
        LinkedHashSet<Long> set = new LinkedHashSet<>();
        for (String part : value.split("-")) {
            if (part == null || part.trim().isEmpty()) {
                continue;
            }
            try {
                long id = Long.parseLong(part.trim());
                if (id > 0) {
                    set.add(id);
                }
            } catch (NumberFormatException ignored) {
                // 忽略非法片段
            }
            if (set.size() == MAX_SIZE) {
                break;
            }
        }
        result.addAll(set);
        return result;
    }

    String serialize(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Long id : ids) {
            if (id == null) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('-');
            }
            sb.append(id);
        }
        return sb.toString();
    }
}
