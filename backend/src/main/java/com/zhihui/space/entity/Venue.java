package com.zhihui.space.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@TableName("venue")
public class Venue {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String type;

    private Integer level;

    private String location;

    private Integer capacity;

    private LocalTime openTime;

    private LocalTime closeTime;

    private String description;

    private Integer status;

    private LocalDateTime createTime;
}