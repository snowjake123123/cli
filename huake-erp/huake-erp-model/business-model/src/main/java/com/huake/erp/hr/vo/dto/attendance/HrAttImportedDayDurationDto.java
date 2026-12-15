package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 已通过导入申请可明确归属到单个业务日的时长，不拆分跨日整单数量。
 *
 * @author sunxk
 * @since 2026-11-16
 */
@Getter
@Setter
public class HrAttImportedDayDurationDto {
    /** 来源申请所属业务日期。 */
    private LocalDate bizDate;
    /** 申请类型：2外出、3出差、4加班。 */
    private Integer applyType;
    /** 来源固化分钟；天制且无换算依据时为空。 */
    private Integer minutes;
    /** 来源明确提供的出差半日数换算成天，不根据小时猜天数。 */
    private BigDecimal travelDays;
}
