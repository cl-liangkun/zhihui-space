package com.zhihui.space.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhihui.space.entity.ActivitySignup;
import com.zhihui.space.entity.User;
import com.zhihui.space.mapper.ActivitySignupMapper;
import com.zhihui.space.mapper.UserMapper;
import com.zhihui.space.service.ActivitySignupService;
import com.zhihui.space.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ActivitySignupController {

    private final ActivitySignupService activitySignupService;
    private final ActivitySignupMapper activitySignupMapper;
    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;

    public ActivitySignupController(ActivitySignupService activitySignupService,
                                    ActivitySignupMapper activitySignupMapper,
                                    UserMapper userMapper, JwtUtil jwtUtil) {
        this.activitySignupService = activitySignupService;
        this.activitySignupMapper = activitySignupMapper;
        this.userMapper = userMapper;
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

    @PostMapping("/activities/{id}/signup")
    public Object signup(@RequestHeader(value = "Authorization", required = false) String auth,
                         @PathVariable Long id) {
        Claims c = parse(auth);
        Map<String, Object> r = new HashMap<>();
        if (c == null) {
            r.put("code", 401);
            r.put("message", "请先登录");
            return r;
        }
        return activitySignupService.signup(id, uid(c));
    }

    @DeleteMapping("/activities/{id}/signup")
    public Object cancel(@RequestHeader(value = "Authorization", required = false) String auth,
                         @PathVariable Long id) {
        Claims c = parse(auth);
        Map<String, Object> r = new HashMap<>();
        if (c == null) {
            r.put("code", 401);
            r.put("message", "请先登录");
            return r;
        }
        return activitySignupService.cancel(id, uid(c));
    }

    @GetMapping("/activities/{id}/signup-info")
    public Object info(@RequestHeader(value = "Authorization", required = false) String auth,
                       @PathVariable Long id) {
        Claims c = parse(auth);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("count", activitySignupService.count(id));
        r.put("signed", c != null && activitySignupService.signed(id, uid(c)));
        return r;
    }

    @GetMapping("/admin/activities/{id}/signups")
    public Object adminList(@RequestHeader(value = "Authorization", required = false) String auth,
                            @PathVariable Long id) {
        Claims c = parse(auth);
        if (c == null || !"ADMIN".equals(c.get("role"))) {
            Map<String, Object> r = new HashMap<>();
            r.put("code", 403);
            r.put("message", "需要管理员权限");
            return r;
        }
        List<ActivitySignup> list = activitySignupMapper.selectList(new QueryWrapper<ActivitySignup>()
                .eq("activity_id", id).orderByAsc("create_time"));
        List<Map<String, Object>> out = new ArrayList<>();
        for (ActivitySignup s : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            User u = userMapper.selectById(s.getUserId());
            m.put("userName", u == null ? "" : u.getUsername());
            m.put("createTime", s.getCreateTime() == null ? "" : s.getCreateTime().toString());
            out.add(m);
        }
        return out;
    }
}