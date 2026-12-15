package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件定时发送任务表(MailTimedRecord)实体类
 *
 * @author sunxk
 * @since 2023-10-08
 */

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode
@TableName(value = "mail_timed_record")
@ApiModel(value = "MailTimedRecord", description = "邮件定时发送任务表")
public class MailTimedRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = -64144488180275160L;


    @ApiModelProperty("id")
    @TableId
    private Long id;

    @ApiModelProperty("邮箱账号id")
    private Long accountId;

    @ApiModelProperty("邮件id")
    private Long mailId;

    @ApiModelProperty("时区code")
    private String utcZoneCode;

    @ApiModelProperty("所在时区发送时间")
    private Date zoneSendTime;

    @ApiModelProperty("预期发送时间(北京时间)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date expectSendTime;

    @ApiModelProperty("实际发送时间")
    private Date realitySendTime;

    @ApiModelProperty("执行状态 -1-未执行 0-成功 1-失败")
    private Integer executeStatus;

    @ApiModelProperty("删除标志 0未刪除 1已刪除")
    private Integer deleteFlag;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("租户id")
    private Long tenantId;

    public MailTimedRecord(Long mailId, Date expectSendTime) {
        this.mailId = mailId;
        this.expectSendTime = expectSendTime;
    }

}

