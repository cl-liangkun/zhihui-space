package com.zhihui.space.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("device_repair")
public class DeviceRepair {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long deviceId;

    private String reason;

    private String status;

    private Long handlerId;

    private LocalDateTime fixTime;

    private LocalDateTime createTime;
}