package com.huake.erp.mail.vo.send;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class MassSingleShowTaskMutationResultVo {
    private Long taskId;
    private String taskState;
    private Long taskVersion;
    private LocalDate oldQuotaDate;
    private LocalDate newQuotaDate;
    private Integer oldRecipientCount;
    private Integer newRecipientCount;
    private Integer releasedCount;
    private Integer oldDateRemainingCount;
    private Integer newDateRemainingCount;
}
