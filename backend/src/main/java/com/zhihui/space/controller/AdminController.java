package com.zhihui.space.controller;

import com.zhihui.space.service.ReservationService;
import com.zhihui.space.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final ReservationService reservationService;
    private final JwtUtil jwtUtil;

    public AdminController(ReservationService reservationService, JwtUtil jwtUtil) {
        this.reservationService = reservationService;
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

    @GetMapping("/reservations")
    public Object list(@RequestHeader(value = "Authorization", required = false) String auth) {
        if (adminClaims(auth) == null) {
            return deny();
        }
        return reservationService.adminList();
    }

    @PutMapping("/reservations/{id}/audit")
    public Map<String, Object> audit(@RequestHeader(value = "Authorization", required = false) String auth,
                                     @PathVariable Long id,
                                     @RequestBody Map<String, String> body) {
        Claims c = adminClaims(auth);
        if (c == null) {
            return deny();
        }
        Long auditorId = ((Number) c.get("uid")).longValue();
        return reservationService.audit(auditorId, id, body.get("status"));
    }
}