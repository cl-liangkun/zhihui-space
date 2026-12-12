package com.zhihui.space.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhihui.space.entity.Device;
import com.zhihui.space.entity.DeviceRepair;
import com.zhihui.space.entity.User;
import com.zhihui.space.mapper.DeviceMapper;
import com.zhihui.space.mapper.DeviceRepairMapper;
import com.zhihui.space.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DeviceRepairService {

    private final DeviceRepairMapper repairMapper;
    private final DeviceMapper deviceMapper;
    private final UserMapper userMapper;

    public DeviceRepairService(DeviceRepairMapper repairMapper, DeviceMapper deviceMapper, UserMapper userMapper) {
        this.repairMapper = repairMapper;
        this.deviceMapper = deviceMapper;
        this.userMapper = userMapper;
    }

    public Map<String, Object> report(Long userId, Long deviceId, String reason) {
        Map<String, Object> r = new HashMap<>();
        if (deviceId == null) {
            r.put("code", 400);
            r.put("message", "请选择设备");
            return r;
        }
        DeviceRepair d = new DeviceRepair();
        d.setUserId(userId);
        d.setDeviceId(deviceId);
        d.setReason(reason == null ? "" : reason);
        d.setStatus("PENDING");
        d.setCreateTime(LocalDateTime.now());
        repairMapper.insert(d);
        r.put("code", 200);
        r.put("message", "报修已提交，等待处理");
        return r;
    }

    private List<Map<String, Object>> enrich(List<DeviceRepair> list) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (DeviceRepair d : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            Device dev = deviceMapper.selectById(d.getDeviceId());
            m.put("deviceName", dev == null ? "" : dev.getName());
            User u = userMapper.selectById(d.getUserId());
            m.put("userName", u == null ? "" : u.getUsername());
            m.put("reason", d.getReason());
            m.put("status", d.getStatus());
            m.put("createTime", d.getCreateTime() == null ? "" : d.getCreateTime().toString());
            m.put("fixTime", d.getFixTime() == null ? "" : d.getFixTime().toString());
            out.add(m);
        }
        return out;
    }

    public List<Map<String, Object>> myList(Long userId) {
        List<DeviceRepair> list = repairMapper.selectList(new QueryWrapper<DeviceRepair>()
                .eq("user_id", userId).orderByDesc("create_time"));
        return enrich(list);
    }

    public List<Map<String, Object>> adminList() {
        List<DeviceRepair> list = repairMapper.selectList(new QueryWrapper<DeviceRepair>().orderByDesc("create_time"));
        return enrich(list);
    }

    public Map<String, Object> fix(Long handlerId, Long id) {
        Map<String, Object> r = new HashMap<>();
        DeviceRepair d = repairMapper.selectById(id);
        if (d == null) {
            r.put("code", 404);
            r.put("message", "报修记录不存在");
            return r;
        }
        if (!"PENDING".equals(d.getStatus())) {
            r.put("code", 400);
            r.put("message", "该报修已处理");
            return r;
        }
        d.setStatus("FIXED");
        d.setHandlerId(handlerId);
        d.setFixTime(LocalDateTime.now());
        repairMapper.updateById(d);
        r.put("code", 200);
        r.put("message", "已标记修复");
        return r;
    }
}