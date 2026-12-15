package com.huake.erp.wecom.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 企微回调事件。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_callback_event")
public class WecomCallbackEvent extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "callback_event_id", type = IdType.ASSIGN_ID)
    /** 回调事件主键。 */
    private Long callbackEventId;
    /**
     * 企微组织自建应用配置ID。
     */
    private Long corpAppId;
    /**
     * 基于回调内容生成的去重键。
     */
    private String eventDedupKey;
    /**
     * 企微事件类型。
     */
    private String eventType;
    /**
     * 企微事件发生时间。
     */
    private Date eventTime;
    /**
     * 加密保存的企微回调明文。
     */
    private String payloadCiphertext;
    /**
     * 处理状态：0待处理、1处理中、2成功、3失败、4忽略。
     */
    private Integer processStatus;
    /**
     * 已重试次数。
     */
    private Integer retryCount;
    /**
     * 最近一次处理时间。
     */
    private Date processTime;
    /**
     * 处理失败原因。
     */
    private String errorMessage;
}
