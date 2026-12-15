package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttGroupWorkday;
import com.huake.erp.hr.entity.attendance.HrAttShiftRuleSnapshot;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 打卡内核上下文：人员归属 + 考勤组 + 当日日期规则。
 *
 * <p>不携带 employee/needPunch/attendanceDate 影子字段，一律以 owner 或显式业务日期为准。</p>
 *
 * @author lwk
 * @since 2026-09-23
 */
@Getter
@Setter
@ApiModel("打卡内核上下文")
public class HrAttPunchDayContext {

    /**
     * 本次读取或锁定的人员日，只在当前调用链复用，不进入共享配置缓存。
     */
    @ApiModelProperty(hidden = true)
    private HrAttDayResult dayResult;

    @ApiModelProperty("业务日期（当天零点）")
    private Date businessDate;

    /**
     * 本次业务日计算采用的人员入职日期，未加载或无日期时为空。
     */
    @ApiModelProperty(hidden = true)
    private Date personnelEntryDate;

    /**
     * 本次业务日计算采用的人员离职日期，未加载或无日期时为空。
     */
    @ApiModelProperty(hidden = true)
    private Date personnelLeaveDate;

    /**
     * 是否已经批量加载人员日期；无日期也需要标记已加载。
     */
    @ApiModelProperty(hidden = true)
    private boolean personnelDatesLoaded;

    /**
     * 该业务日人员是否具备考勤资格；历史或旧消息未知时为空。
     */
    @ApiModelProperty(hidden = true)
    private Boolean personnelEligible;

    /**
     * 前一业务日晚走换得的本日可晚到分钟，空表示本次尚未加载。
     */
    @ApiModelProperty(hidden = true)
    private Integer previousLateAllowanceMinutes;

    @ApiModelProperty("人员归属（含是否需要打卡与员工摘要）")
    private HrAttScopeOwnerVo owner;

    @ApiModelProperty("当前唯一考勤组，未归组时为空")
    private HrAttGroup group;

    @ApiModelProperty("当日日期规则，未归组或组缺失时为空")
    private HrAttDayRuleVo dayRule;

    /**
     * 组与日期规则所依据的不可变运行版本ID。
     *
     * <p>未归组时为空；已归组却缺快照必须失败，不允许回退最新编辑主档。</p>
     */
    @ApiModelProperty("组与日期规则所依据的生效快照ID；未归组时为空")
    private Long groupVersionId;

    /**
     * 本次实际装载的组生效修订号，区别于主档编辑保存 CAS。
     */
    @ApiModelProperty("实际装载的组生效修订号")
    private Long groupVersionNo;

    /**
     * 当日命中班次被冻结的完整内容（时段、休息时段、迟到规则）。
     *
     * <p>组配置、日期规则、班次时段与休息时段必须来自同一份版本快照，
     * 否则改一次班次就会连带改写历史日的迟到、早退与休息判定。
     * 未命中班次时为空，不表示允许回查最新主档。</p>
     */
    @ApiModelProperty("当日命中班次的冻结内容；未命中班次时为空")
    private HrAttShiftRuleSnapshot shiftSnapshot;

    /**
     * 同一生效快照的工作周，供个人规则回显，避免读最新待次日设置。
     */
    @ApiModelProperty(hidden = true)
    private List<HrAttGroupWorkday> workdays = List.of();

    /**
     * 同一生效快照的全部班次摘要及完整内容，仅内存复用。
     */
    @ApiModelProperty(hidden = true)
    private List<HrAttShiftRuleSnapshot> shifts = List.of();
    /**
     * 本业务日原始公共日历性质：1节假日 2调休上班日 3休息日，空为普通日。
     */
    @ApiModelProperty("冻结的公共日历性质：1节假日 2调休上班日 3休息日，空为普通日")
    private Integer calendarDateKind;
    /**
     * 本业务日公共节假日名称，冻结以保留历史确认展示。
     */
    @ApiModelProperty("冻结的公共节假日名称")
    private String calendarHolidayName;
}
