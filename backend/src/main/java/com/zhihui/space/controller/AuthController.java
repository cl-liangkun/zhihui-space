package com.zhihui.space.controller;

import com.zhihui.space.entity.User;
import com.zhihui.space.service.UserService;
import com.zhihui.space.util.JwtUtil;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;

    public AuthController(UserService userService, JwtUtil jwtUtil) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, String> body) {
        Map<String, Object> res = new HashMap<>();
        String username = body.get("username");
        String password = body.get("password");
        String nickname = body.get("nickname");
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            res.put("code", 400);
            res.put("message", "用户名和密码不能为空");
            return res;
        }
        try {
            User u = userService.register(username, password, nickname);
            res.put("code", 200);
            res.put("message", "注册成功");
            res.put("userId", u.getId());
        } catch (RuntimeException e) {
            res.put("code", 400);
            res.put("message", e.getMessage());
        }
        return res;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        Map<String, Object> res = new HashMap<>();
        User u = userService.login(body.get("username"), body.get("password"));
        if (u == null) {
            res.put("code", 401);
            res.put("message", "用户名或密码错误");
            return res;
        }
        String token = jwtUtil.generate(u.getId(), u.getUsername(), u.getRole());
        res.put("code", 200);
        res.put("message", "登录成功");
        res.put("token", token);
        Map<String, Object> info = new HashMap<>();
        info.put("id", u.getId());
        info.put("username", u.getUsername());
        info.put("nickname", u.getNickname());
        info.put("role", u.getRole());
        res.put("user", info);
        return res;
    }
}