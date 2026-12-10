package com.zhihui.space.controller;

import com.zhihui.space.entity.Device;
import com.zhihui.space.entity.Venue;
import com.zhihui.space.service.DeviceService;
import com.zhihui.space.service.ReservationService;
import com.zhihui.space.service.UserService;
import com.zhihui.space.service.VenueService;
import com.zhihui.space.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final ReservationService reservationService;
    private final VenueService venueService;
    private final UserService userService;
    private final DeviceService deviceService;
    private final JwtUtil jwtUtil;

    public AdminController(ReservationService reservationService, VenueService venueService,
                           UserService userService, DeviceService deviceService, JwtUtil jwtUtil) {
        this.reservationService = reservationService;
        this.venueService = venueService;
        this.userService = userService;
        this.deviceService = deviceService;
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

    // ===== 预约审批 =====
    @GetMapping("/reservations")
    public Object reservations(@RequestHeader(value = "Authorization", required = false) String auth) {
        if (adminClaims(auth) == null) return deny();
        return reservationService.adminList();
    }

    @PutMapping("/reservations/{id}/audit")
    public Map<String, Object> audit(@RequestHeader(value = "Authorization", required = false) String auth,
                                     @PathVariable Long id, @RequestBody Map<String, String> body) {
        Claims c = adminClaims(auth);
        if (c == null) return deny();
        Long auditorId = ((Number) c.get("uid")).longValue();
        return reservationService.audit(auditorId, id, body.get("status"), body.get("reason"));
    }

    // ===== 场馆管理 =====
    @GetMapping("/venues")
    public Object venues(@RequestHeader(value = "Authorization", required = false) String auth) {
        if (adminClaims(auth) == null) return deny();
        return venueService.adminList();
    }

    @PostMapping("/venues")
    public Map<String, Object> createVenue(@RequestHeader(value = "Authorization", required = false) String auth,
                                           @RequestBody Venue v) {
        if (adminClaims(auth) == null) return deny();
        venueService.create(v);
        return ok("已新增场馆");
    }

    @PutMapping("/venues/{id}")
    public Map<String, Object> updateVenue(@RequestHeader(value = "Authorization", required = false) String auth,
                                           @PathVariable Long id, @RequestBody Venue v) {
        if (adminClaims(auth) == null) return deny();
        v.setId(id);
        venueService.update(v);
        return ok("已修改场馆");
    }

    @DeleteMapping("/venues/{id}")
    public Map<String, Object> deleteVenue(@RequestHeader(value = "Authorization", required = false) String auth,
                                           @PathVariable Long id) {
        if (adminClaims(auth) == null) return deny();
        venueService.delete(id);
        return ok("已删除场馆");
    }

    // ===== 用户管理 =====
    @GetMapping("/users")
    public Object users(@RequestHeader(value = "Authorization", required = false) String auth) {
        if (adminClaims(auth) == null) return deny();
        return userService.list();
    }

    @PutMapping("/users/{id}/status")
    public Map<String, Object> userStatus(@RequestHeader(value = "Authorization", required = false) String auth,
                                          @PathVariable Long id, @RequestBody Map<String, String> body) {
        if (adminClaims(auth) == null) return deny();
        userService.updateStatus(id, Integer.valueOf(body.get("status")));
        return ok("已修改用户状态");
    }

    // ===== 设备库管理 =====
    @GetMapping("/devices")
    public Object devices(@RequestHeader(value = "Authorization", required = false) String auth) {
        if (adminClaims(auth) == null) return deny();
        return deviceService.list();
    }

    @PostMapping("/devices")
    public Map<String, Object> createDevice(@RequestHeader(value = "Authorization", required = false) String auth,
                                            @RequestBody Device d) {
        if (adminClaims(auth) == null) return deny();
        deviceService.createDevice(d);
        return ok("已新增设备");
    }

    @PutMapping("/devices/{id}")
    public Map<String, Object> updateDevice(@RequestHeader(value = "Authorization", required = false) String auth,
                                            @PathVariable Long id, @RequestBody Device d) {
        if (adminClaims(auth) == null) return deny();
        d.setId(id);
        deviceService.updateDevice(d);
        return ok("已修改设备");
    }

    @DeleteMapping("/devices/{id}")
    public Map<String, Object> deleteDevice(@RequestHeader(value = "Authorization", required = false) String auth,
                                            @PathVariable Long id) {
        if (adminClaims(auth) == null) return deny();
        deviceService.deleteDevice(id);
        return ok("已删除设备");
    }

    // ===== 设备申领审批 =====
    @GetMapping("/device-applies")
    public Object deviceApplies(@RequestHeader(value = "Authorization", required = false) String auth) {
        if (adminClaims(auth) == null) return deny();
        return deviceService.adminApplies();
    }

    @PutMapping("/device-applies/{id}/audit")
    public Map<String, Object> auditApply(@RequestHeader(value = "Authorization", required = false) String auth,
                                          @PathVariable Long id, @RequestBody Map<String, String> body) {
        Claims c = adminClaims(auth);
        if (c == null) return deny();
        Long auditorId = ((Number) c.get("uid")).longValue();
        return deviceService.auditApply(auditorId, id, body.get("status"));
    }
}