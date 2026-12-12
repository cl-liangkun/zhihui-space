package com.zhihui.space.controller;

import com.zhihui.space.service.StatsService;
import com.zhihui.space.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class StatsController {

    private final StatsService statsService;
    private final JwtUtil jwtUtil;

    public StatsController(StatsService statsService, JwtUtil jwtUtil) {
        this.statsService = statsService;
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

    @GetMapping("/stats")
    public Object stats(@RequestHeader(value = "Authorization", required = false) String auth) {
        if (adminClaims(auth) == null) {
            Map<String, Object> r = new HashMap<>();
            r.put("code", 403);
            r.put("message", "需要管理员权限");
            return r;
        }
        return statsService.stats();
    }

    @GetMapping(value = "/stats/export", produces = "text/csv;charset=UTF-8")
    public ResponseEntity<String> export(@RequestHeader(value = "Authorization", required = false) String auth) {
        if (adminClaims(auth) == null) {
            return ResponseEntity.status(403).body("forbidden");
        }
        String csv = "\uFEFF" + statsService.exportCsv();
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=stats.csv")
                .body(csv);
    }
}