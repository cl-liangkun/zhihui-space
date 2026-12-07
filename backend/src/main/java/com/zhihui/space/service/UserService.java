package com.zhihui.space.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhihui.space.entity.User;
import com.zhihui.space.mapper.UserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public User findByUsername(String username) {
        QueryWrapper<User> qw = new QueryWrapper<>();
        qw.eq("username", username);
        return userMapper.selectOne(qw);
    }

    public User register(String username, String rawPassword, String nickname) {
        if (findByUsername(username) != null) {
            throw new RuntimeException("用户名已存在");
        }
        User u = new User();
        u.setUsername(username);
        u.setPassword(encoder.encode(rawPassword));
        u.setNickname(nickname == null || nickname.isBlank() ? username : nickname);
        u.setRole("USER");
        u.setStatus(1);
        u.setCreateTime(LocalDateTime.now());
        userMapper.insert(u);
        return u;
    }

    public User login(String username, String rawPassword) {
        User u = findByUsername(username);
        if (u == null) {
            return null;
        }
        if (u.getStatus() != null && u.getStatus() == 0) {
            return null;
        }
        if (!encoder.matches(rawPassword, u.getPassword())) {
            return null;
        }
        return u;
    }

    public List<User> list() {
        List<User> users = userMapper.selectList(new QueryWrapper<User>().orderByAsc("id"));
        for (User u : users) {
            u.setPassword(null);
        }
        return users;
    }

    public void updateStatus(Long id, Integer status) {
        User u = new User();
        u.setId(id);
        u.setStatus(status);
        userMapper.updateById(u);
    }
}