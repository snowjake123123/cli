package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件发送异常日志
 *
 * @author xiaokang
 * @since 2024-05-09
 */
@Getter
@Setter
@EqualsAndHashCode
@TableName("mail_send_log")
@ApiModel(value = "MailSendErrorLog对象", description = "邮件发送异常日志")
public class MailSendErrorLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("邮件id")
    @TableId
    private Long mailId;

    @ApiModelProperty("发送重试次数")
    private Integer retrySendCount;

    @ApiModelProperty("发送重试时间")
    private Date retrySendTime;

    @ApiModelProperty("最终发送结果0-成功 1-失败")
    private Integer finalSendResult;

    @ApiModelProperty("是否删除")
    private Integer deleteFlag;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;


}
