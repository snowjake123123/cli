package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.TableId;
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
@TableName("mail_single_show_task")
public class MailSingleShowTask implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @TableId
    private Long taskId;
    private Long mailId;
    private Long tenantId;
    private Long orgId;
    private Long accountId;
    private Long submitUserId;
    private String requestId;
    private String requestPayloadHash;
    private String taskMode;
    private LocalDate quotaDate;
    private Date plannedStartAt;
    private Date actualActivatedAt;
    private Date actualFirstSendAt;
    private Integer recipientCount;
    private String quotaState;
    private String taskState;
    private Long version;
    private Integer currentRevision;
    private Integer minIntervalSeconds;
    private Integer maxIntervalSeconds;
    private String quotaSubjectKey;
    private String senderFingerprint;
    private Boolean projectionPending;
    private Integer successCount;
    private Integer failedCount;
    private Integer unknownCount;
    private Date cancelledAt;
    private Long cancelledBy;
    private Date modifiedAt;
    private Long modifiedBy;
    private String lastError;
    private Date createTime;
    private Date updateTime;
}
