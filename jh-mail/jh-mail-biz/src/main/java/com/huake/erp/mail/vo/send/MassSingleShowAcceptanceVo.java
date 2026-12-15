package com.huake.erp.mail.vo.send;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class MassSingleShowAcceptanceVo {
    private final Long taskId;
    private final Long mailId;
    private final LocalDate quotaDate;
    private final Integer acceptedCount;
    private final Integer remainingCount;
    private final String taskState;
    private final Long taskVersion;
    private final boolean replayed;
}
