package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

@Getter
@Setter
@ToString
@TableName("mail_single_show_dispatch_lane")
public class MailSingleShowDispatchLane implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @TableId
    private String senderFingerprint;
    private Date nextSendAt;
    private String leaseOwner;
    private String leaseToken;
    private Long fenceVersion;
    private Date leaseUntil;
    private Long currentDetailId;
    private Date createTime;
    private Date updateTime;
}
