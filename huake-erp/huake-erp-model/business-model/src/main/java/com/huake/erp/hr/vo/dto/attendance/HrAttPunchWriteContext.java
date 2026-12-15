package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 打卡写入上下文，汇集一次写入所需的全部校验结果。
 *
 * <p>由 HrAttPunchWriteService 逐段装配，供 guard 与 persist 两阶段共用，
 * 避免各段重复查询，也避免字段层层传参。</p>
 *
 * @author lwk
 * @since 2026-09-29
 */
@Getter
@Setter
public class HrAttPunchWriteContext {

    /**
     * 目标节点。
     */
    private HrAttDayNode node;

    /**
     * 人员归属。
     */
    private HrAttScopeOwnerVo owner;

    /**
     * 当日上下文，含考勤组与班次。
     */
    private HrAttPunchDayContext dayContext;

    /**
     * 已有日结果，可为空。
     */
    private HrAttDayResult dayResult;

    /**
     * 节点当前有效打卡事实，可为空。
     */
    private HrAttPunchEvent oldEvent;

    /**
     * 待替换的外勤审批事实，同一节点历史重复提交时一并失效。
     */
    private List<HrAttPunchEvent> pendingFieldEvents = List.of();

    /**
     * 现场校验命中的地点名称。
     */
    private String locationName;

    /**
     * 服务端实际命中的打卡方式：1定位、2Wi-Fi；外勤未进行范围匹配时为空。
     */
    private Integer method;
}
