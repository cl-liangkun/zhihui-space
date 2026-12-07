package com.zhihui.space.controller;

import com.zhihui.space.service.ReservationService;
import com.zhihui.space.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ReservationController {

    private final ReservationService reservationService;
    private final JwtUtil jwtUtil;

    public ReservationController(ReservationService reservationService, JwtUtil jwtUtil) {
        this.reservationService = reservationService;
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

    @GetMapping("/venues/{id}/calendar")
    public List<Map<String, Object>> calendar(@PathVariable Long id, @RequestParam String date) {
        return reservationService.calendar(id, date);
    }

    @PostMapping("/reservations")
    public Map<String, Object> create(@RequestHeader(value = "Authorization", required = false) String auth,
                                      @RequestBody Map<String, String> body) {
        Long userId = uid(auth);
        if (userId == null) {
            Map<String, Object> r = new HashMap<>();
            r.put("code", 401);
            r.put("message", "请先登录");
            return r;
        }
        Long venueId = body.get("venueId") == null ? null : Long.valueOf(body.get("venueId"));
        Long slotId = body.get("slotId") == null ? null : Long.valueOf(body.get("slotId"));
        return reservationService.create(userId, venueId, body.get("date"), slotId);
    }

    @GetMapping("/reservations/my")
    public Object my(@RequestHeader(value = "Authorization", required = false) String auth) {
        Long userId = uid(auth);
        if (userId == null) {
            Map<String, Object> r = new HashMap<>();
            r.put("code", 401);
            r.put("message", "请先登录");
            return r;
        }
        return reservationService.myList(userId);
    }

    @PutMapping("/reservations/{id}/cancel")
    public Map<String, Object> cancel(@RequestHeader(value = "Authorization", required = false) String auth,
                                      @PathVariable Long id) {
        Long userId = uid(auth);
        if (userId == null) {
            Map<String, Object> r = new HashMap<>();
            r.put("code", 401);
            r.put("message", "请先登录");
            return r;
        }
        return reservationService.cancel(userId, id);
    }
}