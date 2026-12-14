package com.zhihui.space.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("reservation")
public class Reservation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long venueId;

    private LocalDate reserveDate;

    private Long slotId;

    private String purpose;

    private Integer attendees;

    private String projectName;

    private String status;

    private String qrToken;

    private Long auditorId;

    private LocalDateTime auditTime;

    private String rejectReason;

    private String cancelReason;

    private LocalDateTime createTime;
}