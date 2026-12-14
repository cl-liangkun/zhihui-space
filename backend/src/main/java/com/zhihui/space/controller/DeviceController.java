package com.zhihui.space.controller;

import com.zhihui.space.service.DeviceService;
import com.zhihui.space.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DeviceController {

    private final DeviceService deviceService;
    private final JwtUtil jwtUtil;

    public DeviceController(DeviceService deviceService, JwtUtil jwtUtil) {
        this.deviceService = deviceService;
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

    private Map<String, Object> needLogin() {
        Map<String, Object> r = new HashMap<>();
        r.put("code", 401);
        r.put("message", "请先登录");
        return r;
    }

    @GetMapping("/devices")
    public Object devices() {
        return deviceService.list();
    }

    @PostMapping("/device-applies")
    public Object apply(@RequestHeader(value = "Authorization", required = false) String auth,
                        @RequestBody Map<String, String> body) {
        Long userId = uid(auth);
        if (userId == null) {
            return needLogin();
        }
        Long deviceId = body.get("deviceId") == null ? null : Long.valueOf(body.get("deviceId"));
        Long venueId = body.get("venueId") == null || body.get("venueId").isBlank() ? null : Long.valueOf(body.get("venueId"));
        Integer qty = body.get("quantity") == null ? 1 : Integer.valueOf(body.get("quantity"));
        return deviceService.apply(userId, deviceId, venueId, qty, body.get("reason"));
    }

    @GetMapping("/device-applies/my")
    public Object my(@RequestHeader(value = "Authorization", required = false) String auth) {
        Long userId = uid(auth);
        if (userId == null) {
            return needLogin();
        }
        return deviceService.myApplies(userId);
    }

    @PutMapping("/device-applies/{id}/return")
    public Object returnDevice(@RequestHeader(value = "Authorization", required = false) String auth,
                               @PathVariable Long id,
                               @RequestBody(required = false) Map<String, String> body) {
        Long userId = uid(auth);
        if (userId == null) {
            return needLogin();
        }
        String note = body == null ? "" : body.get("damageNote");
        return deviceService.returnApply(userId, id, note);
    }

    @PutMapping("/device-applies/{id}/cancel")
    public Object cancelApply(@RequestHeader(value = "Authorization", required = false) String auth,
                              @PathVariable Long id,
                              @RequestBody(required = false) Map<String, String> body) {
        Long userId = uid(auth);
        if (userId == null) {
            return needLogin();
        }
        String reason = body == null ? "" : body.get("reason");
        return deviceService.cancelApply(userId, id, reason);
    }
}