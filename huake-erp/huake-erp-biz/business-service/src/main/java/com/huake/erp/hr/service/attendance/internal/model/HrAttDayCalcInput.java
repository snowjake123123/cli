package com.huake.erp.hr.service.attendance.internal.model;

import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttLeaveCover;
import com.huake.erp.hr.entity.attendance.HrAttOvertime;
import com.huake.erp.hr.entity.attendance.HrAttShiftRest;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.entity.attendance.HrAttTravelSegment;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 员工业务日重算输入。
 *
 * <p>全部数据由调用方装载完毕后再传入，计算组件内部不再访问数据库。
 * 单员工重算由 {@code HrAttDayCalcService} 逐项查询填充；批量重算由
 * {@code HrAttDayBatchRecalcService} 一次批量查询后按员工分发。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
@Getter
@Setter
public class HrAttDayCalcInput {

    /**
     * 已装配的内核上下文（归属 + 组 + 当日日期规则）。
     */
    private HrAttPunchDayContext context;

    /**
     * 本次服务端重算来源，可为空；内核统一按保守兜底处理缺省值。
     */
    private HrAttRecalcContext recalcContext;

    /**
     * 当前用户（租户/组织/用户三要素）。
     */
    private SimpleUserInfo user;

    /**
     * 当日班次时段，按段号升序。
     */
    private List<HrAttShiftSegment> segments = new ArrayList<>();

    /**
     * 指定业务区间内的四类已通过申请。
     */
    private List<HrAttApply> applies = new ArrayList<>();

    /**
     * 当日全部有效打卡事实。
     */
    private List<HrAttPunchEvent> facts = new ArrayList<>();

    /**
     * 数据库中该员工业务日已有的原生节点。
     */
    private List<HrAttDayNode> existingNodes = new ArrayList<>();

    /**
     * 班次休息段，用于出勤与申请时长扣休。
     */
    private List<HrAttShiftRest> rests = new ArrayList<>();

    /**
     * 已通过请假提交时固化的覆盖段，禁止使用新班次改写原请假时长。
     */
    private List<HrAttLeaveCover> leaveCovers = new ArrayList<>();

    /**
     * 按申请 ID 分组的实际出差行程，用于保留行程之间的空档。
     */
    private Map<Long, List<HrAttTravelSegment>> travelSegmentsByApplyId = Map.of();

    /**
     * 当日已通过加班申请的规则明细。
     */
    private List<HrAttOvertime> overtimes = new ArrayList<>();

    /**
     * 已有的日结果，可为空。
     */
    private HrAttDayResult existingResult;
}
