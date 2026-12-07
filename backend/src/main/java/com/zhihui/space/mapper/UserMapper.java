package com.zhihui.space.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zhihui.space.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}