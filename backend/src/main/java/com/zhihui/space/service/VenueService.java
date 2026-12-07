package com.zhihui.space.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhihui.space.entity.Venue;
import com.zhihui.space.mapper.VenueMapper;
import org.springframework.stereotype.Service;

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
}