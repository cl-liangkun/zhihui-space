package com.zhihui.space.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhihui.space.entity.Venue;
import com.zhihui.space.mapper.VenueMapper;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.List;

@Service
public class VenueService {

    private final VenueMapper venueMapper;

    public VenueService(VenueMapper venueMapper) {
        this.venueMapper = venueMapper;
    }

    public List<Venue> list(String type) {
        QueryWrapper<Venue> qw = new QueryWrapper<>();
        if (type != null && !type.isBlank()) {
            qw.eq("type", type);
        }
        qw.eq("status", 1).orderByAsc("id");
        return venueMapper.selectList(qw);
    }

    public List<Venue> adminList() {
        return venueMapper.selectList(new QueryWrapper<Venue>().orderByDesc("id"));
    }

    public Venue create(Venue v) {
        if (v.getLevel() == null) v.setLevel(1);
        if (v.getStatus() == null) v.setStatus(1);
        if (v.getOpenTime() == null) v.setOpenTime(LocalTime.of(8, 0));
        if (v.getCloseTime() == null) v.setCloseTime(LocalTime.of(22, 0));
        if (v.getCapacity() == null) v.setCapacity(0);
        venueMapper.insert(v);
        return v;
    }

    public Venue update(Venue v) {
        venueMapper.updateById(v);
        return v;
    }

    public void delete(Long id) {
        venueMapper.deleteById(id);
    }
}