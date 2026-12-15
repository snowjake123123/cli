package com.huake.erp.mail.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

public final class MassSingleShowTimeUtil {
    public static final ZoneId QUOTA_ZONE = ZoneId.of("Asia/Shanghai");

    private MassSingleShowTimeUtil() {
    }

    public static LocalDate today() {
        return LocalDate.now(QUOTA_ZONE);
    }

    public static LocalDate quotaDate(Date date) {
        return Instant.ofEpochMilli(date.getTime()).atZone(QUOTA_ZONE).toLocalDate();
    }

    public static Date resetAt(LocalDate quotaDate) {
        return Date.from(quotaDate.plusDays(1).atStartOfDay(QUOTA_ZONE).toInstant());
    }
}
