package com.zhihui.space.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhihui.space.entity.ActivitySignup;
import com.zhihui.space.mapper.ActivitySignupMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class ActivitySignupService {

    private final ActivitySignupMapper activitySignupMapper;

    public ActivitySignupService(ActivitySignupMapper activitySignupMapper) {
        this.activitySignupMapper = activitySignupMapper;
    }

    public Map<String, Object> signup(Long activityId, Long userId) {
        Map<String, Object> r = new HashMap<>();
        Long c = activitySignupMapper.selectCount(new QueryWrapper<ActivitySignup>()
                .eq("activity_id", activityId).eq("user_id", userId));
        if (c != null && c > 0) {
            r.put("code", 409);
            r.put("message", "你已报名该活动");
            return r;
        }
        ActivitySignup s = new ActivitySignup();
        s.setActivityId(activityId);
        s.setUserId(userId);
        s.setCreateTime(LocalDateTime.now());
        activitySignupMapper.insert(s);
        r.put("code", 200);
        r.put("message", "报名成功");
        return r;
    }

    public Map<String, Object> cancel(Long activityId, Long userId) {
        Map<String, Object> r = new HashMap<>();
        int n = activitySignupMapper.delete(new QueryWrapper<ActivitySignup>()
                .eq("activity_id", activityId).eq("user_id", userId));
        if (n > 0) {
            r.put("code", 200);
            r.put("message", "已取消报名");
        } else {
            r.put("code", 404);
            r.put("message", "你还没有报名");
        }
        return r;
    }

    public long count(Long activityId) {
        Long c = activitySignupMapper.selectCount(new QueryWrapper<ActivitySignup>().eq("activity_id", activityId));
        return c == null ? 0 : c;
    }

    public boolean signed(Long activityId, Long userId) {
        Long c = activitySignupMapper.selectCount(new QueryWrapper<ActivitySignup>()
                .eq("activity_id", activityId).eq("user_id", userId));
        return c != null && c > 0;
    }
}