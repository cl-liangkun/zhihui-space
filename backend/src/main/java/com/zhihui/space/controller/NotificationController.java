package com.zhihui.space.controller;

import com.zhihui.space.service.NotificationService;
import com.zhihui.space.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final JwtUtil jwtUtil;

    public NotificationController(NotificationService notificationService, JwtUtil jwtUtil) {
        this.notificationService = notificationService;
        this.jwtUtil = jwtUtil;
    }

    private Long uid(String auth) {
        if (auth == null || !auth.startsWith("Bearer ")) {
            return null;
        }
        try {
            Claims c = jwtUtil.parse(auth.substring(7));
            Object o = c.get("uid");
            return o == null ? null : ((Number) o).longValue();
        } catch (Exception e) {
            return null;
        }
    }

    @GetMapping("/my")
    public Object my(@RequestHeader(value = "Authorization", required = false) String auth) {
        Long userId = uid(auth);
        if (userId == null) {
            Map<String, Object> r = new HashMap<>();
            r.put("code", 401);
            r.put("message", "请先登录");
            return r;
        }
        return notificationService.myList(userId);
    }

    @GetMapping("/unread-count")
    public Object unread(@RequestHeader(value = "Authorization", required = false) String auth) {
        Long userId = uid(auth);
        Map<String, Object> r = new HashMap<>();
        if (userId == null) {
            r.put("count", 0);
            return r;
        }
        r.put("count", notificationService.unreadCount(userId));
        return r;
    }

    @PutMapping("/{id}/read")
    public Object read(@RequestHeader(value = "Authorization", required = false) String auth,
                       @PathVariable Long id) {
        Long userId = uid(auth);
        Map<String, Object> r = new HashMap<>();
        if (userId == null) {
            r.put("code", 401);
            r.put("message", "请先登录");
            return r;
        }
        notificationService.markRead(id, userId);
        r.put("code", 200);
        r.put("message", "已读");
        return r;
    }
}