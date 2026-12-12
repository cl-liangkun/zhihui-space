package com.zhihui.space.controller;

import com.zhihui.space.service.DeviceRepairService;
import com.zhihui.space.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DeviceRepairController {

    private final DeviceRepairService deviceRepairService;
    private final JwtUtil jwtUtil;

    public DeviceRepairController(DeviceRepairService deviceRepairService, JwtUtil jwtUtil) {
        this.deviceRepairService = deviceRepairService;
        this.jwtUtil = jwtUtil;
    }

    private Claims parse(String auth) {
        if (auth == null || !auth.startsWith("Bearer ")) {
            return null;
        }
        try {
            return jwtUtil.parse(auth.substring(7));
        } catch (Exception e) {
            return null;
        }
    }

    private Long uid(Claims c) {
        Object o = c.get("uid");
        return o == null ? null : ((Number) o).longValue();
    }

    private Map<String, Object> needLogin() {
        Map<String, Object> r = new HashMap<>();
        r.put("code", 401);
        r.put("message", "请先登录");
        return r;
    }

    private Map<String, Object> deny() {
        Map<String, Object> r = new HashMap<>();
        r.put("code", 403);
        r.put("message", "需要管理员权限");
        return r;
    }

    @PostMapping("/device-repairs")
    public Object report(@RequestHeader(value = "Authorization", required = false) String auth,
                         @RequestBody Map<String, String> body) {
        Claims c = parse(auth);
        if (c == null) return needLogin();
        Long deviceId = body.get("deviceId") == null ? null : Long.valueOf(body.get("deviceId"));
        return deviceRepairService.report(uid(c), deviceId, body.get("reason"));
    }

    @GetMapping("/device-repairs/my")
    public Object my(@RequestHeader(value = "Authorization", required = false) String auth) {
        Claims c = parse(auth);
        if (c == null) return needLogin();
        return deviceRepairService.myList(uid(c));
    }

    @GetMapping("/admin/device-repairs")
    public Object adminList(@RequestHeader(value = "Authorization", required = false) String auth) {
        Claims c = parse(auth);
        if (c == null || !"ADMIN".equals(c.get("role"))) return deny();
        return deviceRepairService.adminList();
    }

    @PutMapping("/admin/device-repairs/{id}/fix")
    public Object fix(@RequestHeader(value = "Authorization", required = false) String auth,
                      @PathVariable Long id) {
        Claims c = parse(auth);
        if (c == null) return needLogin();
        if (!"ADMIN".equals(c.get("role"))) return deny();
        return deviceRepairService.fix(uid(c), id);
    }
}