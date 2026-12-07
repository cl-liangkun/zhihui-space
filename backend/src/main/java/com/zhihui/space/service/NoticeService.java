package com.zhihui.space.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhihui.space.entity.Notice;
import com.zhihui.space.mapper.NoticeMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NoticeService {

    private final NoticeMapper noticeMapper;

    public NoticeService(NoticeMapper noticeMapper) {
        this.noticeMapper = noticeMapper;
    }

    public List<Notice> list() {
        return noticeMapper.selectList(new QueryWrapper<Notice>().orderByDesc("create_time"));
    }

    public Notice create(Notice n) {
        noticeMapper.insert(n);
        return n;
    }

    public void delete(Long id) {
        noticeMapper.deleteById(id);
    }
}