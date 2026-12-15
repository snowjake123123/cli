package com.huake.erp.common.entity;

import lombok.Data;

import java.time.LocalDate;

@Data
public class DateRange {
    private LocalDate startDate; // 同步起始日期
    private LocalDate endDate;   // 同步结束日期

    public DateRange(LocalDate startDate, LocalDate endDate) {
        this.startDate = startDate;
        this.endDate = endDate;
    }
}
