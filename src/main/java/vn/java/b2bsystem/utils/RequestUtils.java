package vn.java.b2bsystem.utils;

import jakarta.servlet.http.HttpServletRequest;

public class RequestUtils {

    public static String getIpAddress(HttpServletRequest request) {
        if (request == null) return "Unknown IP";
        String ipAddress = request.getHeader("X-Forwarded-For");
        if (ipAddress == null || ipAddress.isBlank()) {
            ipAddress = request.getRemoteAddr();
        }
        return (ipAddress != null && !ipAddress.isBlank()) ? ipAddress : "127.0.0.1";
    }

    public static String getDevice(HttpServletRequest request) {
        if (request == null) return "Unknown Device";
        String userAgent = request.getHeader("User-Agent");
        if (userAgent == null || userAgent.isBlank()) return "Unknown Device";
        if (userAgent.contains("Mobile")) return "Mobile (" + (userAgent.contains("Android") ? "Android" : "iOS") + ")";
        if (userAgent.contains("Windows")) return "Windows Desktop";
        if (userAgent.contains("Macintosh")) return "Mac OS";
        if (userAgent.contains("Linux")) return "Linux Desktop";
        return userAgent.substring(0, Math.min(40, userAgent.length()));
    }
}
