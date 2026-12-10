package com.zhihui.space.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhihui.space.entity.Notification;
import com.zhihui.space.mapper.NotificationMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationMapper notificationMapper;

    public NotificationService(NotificationMapper notificationMapper) {
        this.notificationMapper = notificationMapper;
    }

    public void create(Long userId, String title, String content) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setTitle(title);
        n.setContent(content == null ? "" : content);
        n.setIsRead(0);
        n.setCreateTime(LocalDateTime.now());
        notificationMapper.insert(n);
    }

    public List<Notification> myList(Long userId) {
        return notificationMapper.selectList(new QueryWrapper<Notification>()
                .eq("user_id", userId).orderByDesc("create_time"));
    }

    public long unreadCount(Long userId) {
        Long c = notificationMapper.selectCount(new QueryWrapper<Notification>()
                .eq("user_id", userId).eq("is_read", 0));
        return c == null ? 0 : c;
    }

    public boolean markRead(Long id, Long userId) {
        Notification n = notificationMapper.selectById(id);
        if (n == null || !n.getUserId().equals(userId)) {
            return false;
        }
        n.setIsRead(1);
        notificationMapper.updateById(n);
        return true;
    }
}