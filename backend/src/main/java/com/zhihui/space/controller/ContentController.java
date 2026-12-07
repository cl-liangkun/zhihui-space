package com.zhihui.space.controller;

import com.zhihui.space.entity.Activity;
import com.zhihui.space.entity.Notice;
import com.zhihui.space.service.ActivityService;
import com.zhihui.space.service.NoticeService;
import com.zhihui.space.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ContentController {

    private final NoticeService noticeService;
    private final ActivityService activityService;
    private final JwtUtil jwtUtil;

    public ContentController(NoticeService noticeService, ActivityService activityService, JwtUtil jwtUtil) {
        this.noticeService = noticeService;
        this.activityService = activityService;
        this.jwtUtil = jwtUtil;
    }

    private Claims adminClaims(String auth) {
        if (auth == null || !auth.startsWith("Bearer ")) {
            return null;
        }
        try {
            Claims c = jwtUtil.parse(auth.substring(7));
            if (!"ADMIN".equals(c.get("role"))) {
                return null;
            }
            return c;
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Object> deny() {
        Map<String, Object> r = new HashMap<>();
        r.put("code", 403);
        r.put("message", "需要管理员权限");
        return r;
    }

    private Map<String, Object> ok(String msg) {
        Map<String, Object> r = new HashMap<>();
        r.put("code", 200);
        r.put("message", msg);
        return r;
    }

    // 用户端查看
    @GetMapping("/notices")
    public List<Notice> notices() {
        return noticeService.list();
    }

    @GetMapping("/activities")
    public List<Activity> activities() {
        return activityService.list();
    }

    // 管理端发布/删除
    @PostMapping("/notices")
    public Map<String, Object> createNotice(@RequestHeader(value = "Authorization", required = false) String auth,
                                            @RequestBody Notice n) {
        Claims c = adminClaims(auth);
        if (c == null) return deny();
        n.setPublisherId(((Number) c.get("uid")).longValue());
        noticeService.create(n);
        return ok("已发布公告");
    }

    @DeleteMapping("/notices/{id}")
    public Map<String, Object> deleteNotice(@RequestHeader(value = "Authorization", required = false) String auth,
                                            @PathVariable Long id) {
        if (adminClaims(auth) == null) return deny();
        noticeService.delete(id);
        return ok("已删除公告");
    }

    @PostMapping("/activities")
    public Map<String, Object> createActivity(@RequestHeader(value = "Authorization", required = false) String auth,
                                              @RequestBody Activity a) {
        Claims c = adminClaims(auth);
        if (c == null) return deny();
        a.setPublisherId(((Number) c.get("uid")).longValue());
        activityService.create(a);
        return ok("已发布活动");
    }

    @DeleteMapping("/activities/{id}")
    public Map<String, Object> deleteActivity(@RequestHeader(value = "Authorization", required = false) String auth,
                                              @PathVariable Long id) {
        if (adminClaims(auth) == null) return deny();
        activityService.delete(id);
        return ok("已删除活动");
    }
}