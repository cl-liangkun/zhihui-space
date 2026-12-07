package com.zhihui.space.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhihui.space.entity.Activity;
import com.zhihui.space.mapper.ActivityMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ActivityService {

    private final ActivityMapper activityMapper;

    public ActivityService(ActivityMapper activityMapper) {
        this.activityMapper = activityMapper;
    }

    public List<Activity> list() {
        return activityMapper.selectList(new QueryWrapper<Activity>().orderByDesc("start_time"));
    }

    public Activity create(Activity a) {
        activityMapper.insert(a);
        return a;
    }

    public void delete(Long id) {
        activityMapper.deleteById(id);
    }
}