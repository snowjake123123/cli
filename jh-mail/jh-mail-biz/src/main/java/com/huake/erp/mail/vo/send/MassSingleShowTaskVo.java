package com.huake.erp.mail.vo.send;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.mail.entity.MailSingleShowDetail;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

@Getter
@Setter
public class MassSingleShowTaskVo {
    private Long taskId;
    private Long mailId;
    private Long accountId;
    private String taskMode;
    private String taskState;
    private String quotaState;
    private Long taskVersion;
    private LocalDate quotaDate;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date plannedStartAt;
    private Integer recipientCount;
    private Integer successCount;
    private Integer failedCount;
    private Integer unknownCount;
    private Integer sameDayEditableLimit;
    private Boolean editable;
    private List<String> recipients;
    private List<MailSingleShowDetail> details;
}
