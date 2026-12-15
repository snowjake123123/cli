package com.huake.erp.common.entity;


import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * 单条主表数据的当日消息统计DTO
 * 用于接收“会话+账号+日期”维度的消息数/最后消息/最后消息时间
 */
@Data
public class DailyMessageStatDTO {
    /**
     * 主表ID
     */
    private Long mainId;

    /**
     * 会话id
     */
    private String serialized;

    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 当日消息数量
     */
    private Integer dailyMessageCount;

    /**
     * 当日最后一条消息内容
     */
    private String lastMessage;

    /**
     * 当日最后一条消息时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date lastMessageTime;

    /**
     * 主表的汇总时间（create_time）
     */
    private Date createTime;
}
