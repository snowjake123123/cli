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
@TableName("mail_single_show_task_change")
public class MailSingleShowTaskChange implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @TableId
    private Long id;
    private Long taskId;
    private String operationId;
    private Long operatorUserId;
    private String operationType;
    private String requestPayloadHash;
    private Long beforeVersion;
    private Long afterVersion;
    private Integer beforeRevision;
    private Integer afterRevision;
    private LocalDate oldQuotaDate;
    private LocalDate newQuotaDate;
    private Integer oldRecipientCount;
    private Integer newRecipientCount;
    private String responseSnapshot;
    private Date createTime;
}
