package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件链路
 */
@Setter
@Getter
@ToString
@TableName(value = "mail_chain")
@ApiModel(value = "MailSendTrace", description = "邮件链路追踪")
public class MailChain implements Serializable {

    @Serial
    private static final long serialVersionUID = 543450229964129383L;
    /**
     * 邮件id
     */
    @ApiModelProperty("邮件id")
    @TableId
    private Long mailId;
    /**
     * 邮件链路
     */
    @ApiModelProperty("邮件链路")
    private String mailChain;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

    public MailChain(Long mailId, String mailChain, Long orgId) {
        this.mailChain = mailChain;
        this.mailId = mailId;
        this.orgId = orgId;
    }
}