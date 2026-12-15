package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.hr.entity.attendance.HrAttApply;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 考勤申请可靠事件负载。
 *
 * <p>多数事件只携带申请快照；产假修改生效等需要重算「原范围 ∪ 新范围」的事件，
 * 把额外日期固化进负载，重放时不再依赖当时的覆盖明细。</p>
 *
 * @author lwk
 * @since 2026-11-27
 */
@Getter
@Setter
public class HrAttApplyEventPayloadDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 额外日期字段名，供消费侧低成本判断负载是否为新格式。
     */
    public static final String EXTRA_DATES_FIELD = "extraDates";

    /**
     * 申请快照。
     */
    private HrAttApply apply;

    /**
     * 除申请当前覆盖范围外还需重算的业务日零点列表，可空。
     */
    private List<Date> extraDates;
}
