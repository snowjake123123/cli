package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

@Getter
@Setter
@ToString
@TableName("mail_single_show_daily_quota")
public class MailSingleShowDailyQuota implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long tenantId;
    private Long orgId;
    private String quotaSubjectKey;
    private Long accountId;
    private LocalDate quotaDate;
    private Integer dailyLimit;
    private Integer reservedCount;
    private Integer consumedCount;
    private Date createTime;
    private Date updateTime;
}
