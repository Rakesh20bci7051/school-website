package com.school.util;

import jakarta.servlet.http.HttpServletRequest;

import java.net.URI;

public final class WebUtil {
    private WebUtil() {}

    /** Redirect back to the page the request came from (path + query only, so no open redirect). */
    public static String back(HttpServletRequest req, String fallback) {
        String ref = req.getHeader("Referer");
        if (ref == null) return "redirect:" + fallback;
        try {
            URI u = URI.create(ref);
            String path = u.getRawPath();
            if (path == null || !path.startsWith("/")) return "redirect:" + fallback;
            return "redirect:" + path + (u.getRawQuery() != null ? "?" + u.getRawQuery() : "");
        } catch (IllegalArgumentException e) {
            return "redirect:" + fallback;
        }
    }
}
