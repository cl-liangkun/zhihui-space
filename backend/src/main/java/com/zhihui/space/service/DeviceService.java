package com.zhihui.space.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhihui.space.entity.Device;
import com.zhihui.space.entity.DeviceApply;
import com.zhihui.space.entity.User;
import com.zhihui.space.mapper.DeviceApplyMapper;
import com.zhihui.space.mapper.DeviceMapper;
import com.zhihui.space.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DeviceService {

    private final DeviceMapper deviceMapper;
    private final DeviceApplyMapper applyMapper;
    private final UserMapper userMapper;

    public DeviceService(DeviceMapper deviceMapper, DeviceApplyMapper applyMapper, UserMapper userMapper) {
        this.deviceMapper = deviceMapper;
        this.applyMapper = applyMapper;
        this.userMapper = userMapper;
    }

    // ===== 设备库 =====
    public List<Device> list() {
        return deviceMapper.selectList(new QueryWrapper<Device>().orderByAsc("id"));
    }

    public Device createDevice(Device d) {
        if (d.getQuantity() == null) d.setQuantity(0);
        if (d.getAvailable() == null) d.setAvailable(d.getQuantity());
        if (d.getStatus() == null) d.setStatus(1);
        deviceMapper.insert(d);
        return d;
    }

    public Device updateDevice(Device d) {
        deviceMapper.updateById(d);
        return d;
    }

    public void deleteDevice(Long id) {
        deviceMapper.deleteById(id);
    }

    // ===== 申领 / 借还 =====
    @Transactional
    public Map<String, Object> apply(Long userId, Long deviceId, Long venueId, Integer quantity, String reason) {
        Map<String, Object> res = new HashMap<>();
        Device d = deviceMapper.selectById(deviceId);
        if (d == null) {
            res.put("code", 404);
            res.put("message", "设备不存在");
            return res;
        }
        if (d.getStatus() != null && d.getStatus() == 2) {
            res.put("code", 400);
            res.put("message", "设备维修中，暂不可借");
            return res;
        }
        int q = quantity == null || quantity < 1 ? 1 : quantity;
        if (d.getAvailable() == null || d.getAvailable() < q) {
            res.put("code", 409);
            res.put("message", "库存不足，可借数量 " + (d.getAvailable() == null ? 0 : d.getAvailable()));
            return res;
        }
        DeviceApply a = new DeviceApply();
        a.setUserId(userId);
        a.setDeviceId(deviceId);
        a.setVenueId(venueId);
        a.setQuantity(q);
        a.setReason(reason == null ? "" : reason);
        a.setStatus("PENDING");
        a.setCreateTime(LocalDateTime.now());
        applyMapper.insert(a);
        res.put("code", 200);
        res.put("message", "申领已提交，等待审核");
        res.put("id", a.getId());
        return res;
    }

    public List<Map<String, Object>> myApplies(Long userId) {
        List<DeviceApply> list = applyMapper.selectList(new QueryWrapper<DeviceApply>()
                .eq("user_id", userId).orderByDesc("create_time"));
        return enrich(list);
    }

    public List<Map<String, Object>> adminApplies() {
        List<DeviceApply> list = applyMapper.selectList(new QueryWrapper<DeviceApply>().orderByDesc("create_time"));
        return enrich(list);
    }

    private List<Map<String, Object>> enrich(List<DeviceApply> list) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (DeviceApply a : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            Device d = deviceMapper.selectById(a.getDeviceId());
            m.put("deviceName", d == null ? "" : d.getName());
            User u = userMapper.selectById(a.getUserId());
            m.put("userName", u == null ? "" : u.getUsername());
            m.put("quantity", a.getQuantity());
            m.put("reason", a.getReason());
            m.put("status", a.getStatus());
            m.put("damageNote", a.getDamageNote());
            m.put("cancelReason", a.getCancelReason() == null ? "" : a.getCancelReason());
            m.put("createTime", a.getCreateTime() == null ? "" : a.getCreateTime().toString());
            m.put("returnTime", a.getReturnTime() == null ? "" : a.getReturnTime().toString());
            out.add(m);
        }
        return out;
    }

    @Transactional
    public Map<String, Object> auditApply(Long auditorId, Long id, String status) {
        Map<String, Object> res = new HashMap<>();
        DeviceApply a = applyMapper.selectById(id);
        if (a == null) {
            res.put("code", 404);
            res.put("message", "申领不存在");
            return res;
        }
        if (!"APPROVED".equals(status) && !"REJECTED".equals(status)) {
            res.put("code", 400);
            res.put("message", "审批状态非法");
            return res;
        }
        if ("APPROVED".equals(status)) {
            Device d = deviceMapper.selectById(a.getDeviceId());
            if (d == null || (d.getAvailable() == null ? 0 : d.getAvailable()) < a.getQuantity()) {
                res.put("code", 409);
                res.put("message", "库存不足，无法通过");
                return res;
            }
            d.setAvailable(d.getAvailable() - a.getQuantity());
            deviceMapper.updateById(d);
        }
        a.setStatus(status);
        a.setAuditorId(auditorId);
        a.setAuditTime(LocalDateTime.now());
        applyMapper.updateById(a);
        res.put("code", 200);
        res.put("message", "APPROVED".equals(status) ? "已通过，可领取" : "已拒绝");
        return res;
    }

    @Transactional
    public Map<String, Object> returnApply(Long userId, Long id, String damageNote) {
        Map<String, Object> res = new HashMap<>();
        DeviceApply a = applyMapper.selectById(id);
        if (a == null || !a.getUserId().equals(userId)) {
            res.put("code", 404);
            res.put("message", "申领不存在");
            return res;
        }
        if (!"APPROVED".equals(a.getStatus())) {
            res.put("code", 400);
            res.put("message", "当前状态不能归还");
            return res;
        }
        Device d = deviceMapper.selectById(a.getDeviceId());
        if (d != null) {
            d.setAvailable((d.getAvailable() == null ? 0 : d.getAvailable()) + a.getQuantity());
            deviceMapper.updateById(d);
        }
        a.setStatus("RETURNED");
        a.setReturnTime(LocalDateTime.now());
        a.setDamageNote(damageNote == null ? "" : damageNote);
        applyMapper.updateById(a);
        res.put("code", 200);
        res.put("message", "已归还");
        return res;
    }

    @Transactional
    public Map<String, Object> cancelApply(Long userId, Long id, String reason) {
        Map<String, Object> res = new HashMap<>();
        DeviceApply a = applyMapper.selectById(id);
        if (a == null || !a.getUserId().equals(userId)) {
            res.put("code", 404);
            res.put("message", "申领不存在");
            return res;
        }
        if (!"PENDING".equals(a.getStatus())) {
            res.put("code", 400);
            res.put("message", "只有待审核的申领才能取消");
            return res;
        }
        if (reason == null || reason.isBlank()) {
            res.put("code", 400);
            res.put("message", "请填写取消原因");
            return res;
        }
        a.setStatus("CANCELED");
        a.setCancelReason(reason.trim());
        applyMapper.updateById(a);
        res.put("code", 200);
        res.put("message", "已取消申领");
        return res;
    }
}