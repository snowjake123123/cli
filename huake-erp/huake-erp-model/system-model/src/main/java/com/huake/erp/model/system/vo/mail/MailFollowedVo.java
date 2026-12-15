package com.huake.erp.model.system.vo.mail;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "MailFollowedVo", description = "邮件处理跟进Vo")
public class MailFollowedVo implements Serializable {


    @Serial
    private static final long serialVersionUID = -3986797400568412524L;

    @ApiModelProperty("邮件id")
    private Long mailId;

    @ApiModelProperty("邮件地址")
    private String mail;

    @ApiModelProperty("邮件主题")
    private String subject;

    /**
     * 原邮件发件人员轻量摘要，不含正文。
     */
    @ApiModelProperty("发件人员摘要")
    private String mailFrom;

    /**
     * 原邮件收件人员轻量摘要，不含正文。
     */
    @ApiModelProperty("收件人员摘要")
    private String mailTo;

    @ApiModelProperty("邮件类型（1发件、2收件）")
    private Integer type;

    /**
     * 邮件详情路由类型：0原始邮件、1分发、2归并、3线索邮件。
     */
    @ApiModelProperty("邮件详情类型：0原始邮件、1分发、2归并、3线索邮件")
    private Integer dispenseType;

    /**
     * 收到该邮件并负责跟进的 CRM 用户 ID。
     */
    @ApiModelProperty("收件归属用户ID")
    private Long ownerUserId;

    @ApiModelProperty("发送时间")
    private Date sendDate;

    /**
     * 收件业务的实际到达时点；CRM 不以消息消费时间补造该值。
     */
    @ApiModelProperty("邮件实际接收时间")
    private Date receivedDate;
}
