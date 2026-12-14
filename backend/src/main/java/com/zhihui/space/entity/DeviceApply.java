package com.zhihui.space.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("device_apply")
public class DeviceApply {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long deviceId;

    private Long venueId;

    private Integer quantity;

    private String reason;

    private String status;

    private String damageNote;

    private String cancelReason;

    private Long auditorId;

    private LocalDateTime auditTime;

    private LocalDateTime returnTime;

    private LocalDateTime createTime;
}