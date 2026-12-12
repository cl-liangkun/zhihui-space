package com.zhihui.space.service;

import com.zhihui.space.entity.Device;
import com.zhihui.space.entity.DeviceApply;
import com.zhihui.space.entity.Reservation;
import com.zhihui.space.entity.Venue;
import com.zhihui.space.mapper.DeviceApplyMapper;
import com.zhihui.space.mapper.DeviceMapper;
import com.zhihui.space.mapper.ReservationMapper;
import com.zhihui.space.mapper.VenueMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class StatsService {

    private final ReservationMapper reservationMapper;
    private final VenueMapper venueMapper;
    private final DeviceMapper deviceMapper;
    private final DeviceApplyMapper deviceApplyMapper;

    public StatsService(ReservationMapper reservationMapper, VenueMapper venueMapper,
                        DeviceMapper deviceMapper, DeviceApplyMapper deviceApplyMapper) {
        this.reservationMapper = reservationMapper;
        this.venueMapper = venueMapper;
        this.deviceMapper = deviceMapper;
        this.deviceApplyMapper = deviceApplyMapper;
    }

    public Map<String, Object> stats() {
        List<Reservation> reservations = reservationMapper.selectList(null);
        List<Venue> venues = venueMapper.selectList(null);
        Map<Long, Long> venueCount = reservations.stream()
                .collect(Collectors.groupingBy(r -> r.getVenueId() == null ? 0L : r.getVenueId(), Collectors.counting()));
        List<Map<String, Object>> venueStats = new ArrayList<>();
        for (Venue v : venues) {
            Map<String, Object> m = new HashMap<>();
            m.put("name", v.getName());
            m.put("count", venueCount.getOrDefault(v.getId(), 0L));
            venueStats.add(m);
        }

        List<DeviceApply> applies = deviceApplyMapper.selectList(null);
        List<Device> devices = deviceMapper.selectList(null);
        Map<Long, Long> deviceCount = applies.stream()
                .collect(Collectors.groupingBy(a -> a.getDeviceId() == null ? 0L : a.getDeviceId(), Collectors.counting()));
        List<Map<String, Object>> deviceStats = new ArrayList<>();
        for (Device d : devices) {
            Map<String, Object> m = new HashMap<>();
            m.put("name", d.getName());
            m.put("count", deviceCount.getOrDefault(d.getId(), 0L));
            deviceStats.add(m);
        }

        Map<String, Long> statusStats = reservations.stream()
                .collect(Collectors.groupingBy(r -> r.getStatus() == null ? "UNKNOWN" : r.getStatus(), Collectors.counting()));

        Map<String, Object> totals = new HashMap<>();
        totals.put("reservations", reservations.size());
        totals.put("venues", venues.size());
        totals.put("devices", devices.size());
        totals.put("deviceApplies", applies.size());

        Map<String, Object> result = new HashMap<>();
        result.put("venueStats", venueStats);
        result.put("deviceStats", deviceStats);
        result.put("statusStats", statusStats);
        result.put("totals", totals);
        return result;
    }

    @SuppressWarnings("unchecked")
    public String exportCsv() {
        Map<String, Object> s = stats();
        StringBuilder sb = new StringBuilder("类型,名称,次数\n");
        List<Map<String, Object>> venueStats = (List<Map<String, Object>>) s.get("venueStats");
        for (Map<String, Object> m : venueStats) {
            sb.append("场馆,").append(m.get("name")).append(",").append(m.get("count")).append("\n");
        }
        List<Map<String, Object>> deviceStats = (List<Map<String, Object>>) s.get("deviceStats");
        for (Map<String, Object> m : deviceStats) {
            sb.append("设备,").append(m.get("name")).append(",").append(m.get("count")).append("\n");
        }
        return sb.toString();
    }
}