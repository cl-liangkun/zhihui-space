package com.zhihui.space.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhihui.space.entity.Reservation;
import com.zhihui.space.entity.TimeSlot;
import com.zhihui.space.entity.User;
import com.zhihui.space.entity.Venue;
import com.zhihui.space.mapper.ReservationMapper;
import com.zhihui.space.mapper.TimeSlotMapper;
import com.zhihui.space.mapper.UserMapper;
import com.zhihui.space.mapper.VenueMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ReservationService {

    private final ReservationMapper reservationMapper;
    private final TimeSlotMapper timeSlotMapper;
    private final VenueMapper venueMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    private static final List<String> ACTIVE = List.of("PENDING", "APPROVED", "CHECKED");

    public ReservationService(ReservationMapper reservationMapper, TimeSlotMapper timeSlotMapper,
                              VenueMapper venueMapper, UserMapper userMapper,
                              NotificationService notificationService) {
        this.reservationMapper = reservationMapper;
        this.timeSlotMapper = timeSlotMapper;
        this.venueMapper = venueMapper;
        this.userMapper = userMapper;
        this.notificationService = notificationService;
    }

    public List<Map<String, Object>> calendar(Long venueId, String date) {
        List<TimeSlot> slots = timeSlotMapper.selectList(new QueryWrapper<TimeSlot>().orderByAsc("sort"));
        List<Reservation> booked = reservationMapper.selectList(new QueryWrapper<Reservation>()
                .eq("venue_id", venueId).eq("reserve_date", date).in("status", ACTIVE));
        Set<Long> bookedIds = new HashSet<>();
        for (Reservation r : booked) {
            bookedIds.add(r.getSlotId());
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (TimeSlot s : slots) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("slotId", s.getId());
            m.put("name", s.getName());
            m.put("startTime", s.getStartTime() == null ? "" : s.getStartTime().toString());
            m.put("endTime", s.getEndTime() == null ? "" : s.getEndTime().toString());
            m.put("booked", bookedIds.contains(s.getId()));
            list.add(m);
        }
        return list;
    }

    @Transactional
    public Map<String, Object> create(Long userId, Long venueId, String date, Long slotId,
                                      String purpose, Integer attendees, String projectName) {
        Map<String, Object> res = new HashMap<>();
        if (venueId == null || slotId == null || date == null || date.isBlank()) {
            res.put("code", 400);
            res.put("message", "参数不完整");
            return res;
        }
        Venue v = venueMapper.selectById(venueId);
        if (v == null) {
            res.put("code", 404);
            res.put("message", "场馆不存在");
            return res;
        }
        Long cnt = reservationMapper.selectCount(new QueryWrapper<Reservation>()
                .eq("venue_id", venueId).eq("reserve_date", date).eq("slot_id", slotId).in("status", ACTIVE));
        if (cnt != null && cnt > 0) {
            res.put("code", 409);
            res.put("message", "该时段已被预约，请换一个");
            return res;
        }
        boolean auto = v.getLevel() != null && v.getLevel() == 1;
        Reservation r = new Reservation();
        r.setUserId(userId);
        r.setVenueId(venueId);
        r.setReserveDate(LocalDate.parse(date));
        r.setSlotId(slotId);
        r.setPurpose(purpose == null ? "" : purpose);
        r.setAttendees(attendees == null ? 0 : attendees);
        r.setProjectName(projectName == null ? "" : projectName);
        r.setStatus(auto ? "APPROVED" : "PENDING");
        r.setQrToken(UUID.randomUUID().toString().replace("-", ""));
        r.setCreateTime(LocalDateTime.now());
        reservationMapper.insert(r);
        res.put("code", 200);
        res.put("message", auto ? "预约成功（普通场馆已直接通过，可签到）" : "预约成功，等待审核");
        res.put("id", r.getId());
        res.put("status", r.getStatus());
        return res;
    }

    public List<Map<String, Object>> myList(Long userId) {
        List<Reservation> list = reservationMapper.selectList(new QueryWrapper<Reservation>()
                .eq("user_id", userId).orderByDesc("create_time"));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Reservation r : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            Venue v = venueMapper.selectById(r.getVenueId());
            m.put("venueName", v == null ? "" : v.getName());
            m.put("venueLevel", v == null || v.getLevel() == null ? 0 : v.getLevel());
            m.put("reserveDate", r.getReserveDate() == null ? "" : r.getReserveDate().toString());
            TimeSlot s = timeSlotMapper.selectById(r.getSlotId());
            m.put("slotName", s == null ? "" : s.getName());
            m.put("purpose", r.getPurpose());
            m.put("attendees", r.getAttendees());
            m.put("projectName", r.getProjectName());
            m.put("status", r.getStatus());
            m.put("rejectReason", r.getRejectReason() == null ? "" : r.getRejectReason());
            m.put("cancelReason", r.getCancelReason() == null ? "" : r.getCancelReason());
            m.put("qrToken", r.getQrToken() == null ? "" : r.getQrToken());
            m.put("createTime", r.getCreateTime() == null ? "" : r.getCreateTime().toString());
            out.add(m);
        }
        return out;
    }

    public Map<String, Object> cancel(Long userId, Long id, String reason) {
        Map<String, Object> res = new HashMap<>();
        Reservation r = reservationMapper.selectById(id);
        if (r == null || !r.getUserId().equals(userId)) {
            res.put("code", 404);
            res.put("message", "预约不存在");
            return res;
        }
        if (!"PENDING".equals(r.getStatus()) && !"APPROVED".equals(r.getStatus())) {
            res.put("code", 400);
            res.put("message", "当前状态不能取消");
            return res;
        }
        if (reason == null || reason.isBlank()) {
            res.put("code", 400);
            res.put("message", "请填写取消原因");
            return res;
        }
        r.setStatus("CANCELED");
        r.setCancelReason(reason.trim());
        reservationMapper.updateById(r);
        res.put("code", 200);
        res.put("message", "已取消预约");
        return res;
    }

    public Map<String, Object> checkin(Long userId, Long id) {
        Map<String, Object> res = new HashMap<>();
        Reservation r = reservationMapper.selectById(id);
        if (r == null || !r.getUserId().equals(userId)) {
            res.put("code", 404);
            res.put("message", "预约不存在");
            return res;
        }
        if (!"APPROVED".equals(r.getStatus())) {
            res.put("code", 400);
            res.put("message", "只有已通过的预约才能签到");
            return res;
        }
        r.setStatus("CHECKED");
        reservationMapper.updateById(r);
        res.put("code", 200);
        res.put("message", "签到成功");
        return res;
    }

    public List<Map<String, Object>> adminList() {
        List<Reservation> list = reservationMapper.selectList(new QueryWrapper<Reservation>().orderByDesc("create_time"));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Reservation r : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            User u = userMapper.selectById(r.getUserId());
            m.put("userName", u == null ? "" : u.getUsername());
            Venue v = venueMapper.selectById(r.getVenueId());
            m.put("venueName", v == null ? "" : v.getName());
            m.put("venueLevel", v == null || v.getLevel() == null ? 0 : v.getLevel());
            m.put("reserveDate", r.getReserveDate() == null ? "" : r.getReserveDate().toString());
            TimeSlot s = timeSlotMapper.selectById(r.getSlotId());
            m.put("slotName", s == null ? "" : s.getName());
            m.put("purpose", r.getPurpose());
            m.put("attendees", r.getAttendees());
            m.put("projectName", r.getProjectName());
            m.put("status", r.getStatus());
            m.put("rejectReason", r.getRejectReason() == null ? "" : r.getRejectReason());
            m.put("cancelReason", r.getCancelReason() == null ? "" : r.getCancelReason());
            m.put("createTime", r.getCreateTime() == null ? "" : r.getCreateTime().toString());
            out.add(m);
        }
        return out;
    }

    public Map<String, Object> audit(Long auditorId, Long id, String status, String reason) {
        Map<String, Object> res = new HashMap<>();
        Reservation r = reservationMapper.selectById(id);
        if (r == null) {
            res.put("code", 404);
            res.put("message", "预约不存在");
            return res;
        }
        if (!"APPROVED".equals(status) && !"REJECTED".equals(status)) {
            res.put("code", 400);
            res.put("message", "审批状态非法");
            return res;
        }
        r.setStatus(status);
        r.setAuditorId(auditorId);
        r.setAuditTime(LocalDateTime.now());
        if ("REJECTED".equals(status)) {
            r.setRejectReason(reason == null ? "" : reason);
        } else {
            r.setRejectReason("");
        }
        reservationMapper.updateById(r);
        String title = "APPROVED".equals(status) ? "预约已通过" : "预约被驳回";
        String msg = "APPROVED".equals(status)
                ? "你的场馆预约已通过，请按时到场并扫码签到。"
                : "你的场馆预约被驳回" + (reason == null || reason.isBlank() ? "。" : "，理由：" + reason);
        notificationService.create(r.getUserId(), title, msg);
        res.put("code", 200);
        res.put("message", "APPROVED".equals(status) ? "已通过" : "已拒绝");
        return res;
    }
}