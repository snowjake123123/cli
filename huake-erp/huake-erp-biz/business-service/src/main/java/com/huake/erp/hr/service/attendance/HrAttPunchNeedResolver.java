package com.huake.erp.hr.service.attendance;

import com.huake.erp.hr.enums.attendance.HrAttPunchStopReasonEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttDayRuleVo;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.dto.attendance.PunchNeed;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

/**
 * 第一级判定：判定某人某天是否需要打卡。
 *
 * <p>本服务把「当天是否需要打卡」从节点构造流程中独立出来，使该判定
 * 具备名字、可被单独测试，而不必构造完整节点计算所需的全部输入。</p>
 *
 * <p>判定优先级为：人员资格失效 &gt; 未归组 &gt; 归属标记无需打卡 &gt; 当日无适用班次。
 * 该优先级与节点构造前的历史判定顺序一致，因此调用方在
 * {@link HrAttDayCalcService} 中必须先调用本服务、通过后才进入第二级。</p>
 *
 * <p>入离职免卡和申请覆盖在后续计算阶段处理，不改变本级的人员资格判定。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
@Slf4j
@Service
public class HrAttPunchNeedResolver {

    /**
     * 判定某人某天是否需要打卡。
     *
     * <p>本方法为纯判定，不查库、不写库、不写缓存，可独立单测。
     * 输入 context 由 {@link HrAttAttendanceContextService#loadCore} 装配，
     * 其中已含归属、考勤组与当日日期规则。</p>
     *
     * <p>本方法刻意不接收班次时段（segments）：时段装载是一次数据库查询，
     * 若判定放在其之后，无需打卡的日子会白查一次。</p>
     *
     * @param context 当日内核上下文（businessDate / owner / group / dayRule）
     * @return 第一级判定结果；needPunch=true 表示需进入第二级
     */
    public static PunchNeed resolve(HrAttPunchDayContext context) {
        // 人员资格已被人事生效结果排除时，必须先停止节点生成，避免被休息日加班分支重新放行。
        if (context != null && Boolean.FALSE.equals(context.getPersonnelEligible())) {
            return PunchNeed.stop(HrAttPunchStopReasonEnum.NO_GROUP);
        }
        // 未归组：连归属都没有，后续班次与日期规则均无从谈起
        if (context == null || context.getOwner() == null
                || context.getOwner().getGroupId() == null) {
            return PunchNeed.stop(HrAttPunchStopReasonEnum.NO_GROUP);
        }
        // 归属标记无需打卡：优先于班次判定，避免被「休息日」抢答
        if (!Boolean.TRUE.equals(context.getOwner().getNeedPunch())) {
            return PunchNeed.stop(HrAttPunchStopReasonEnum.NEED_PUNCH_FALSE);
        }
        // 当日日期规则已判定休息日或法定节假日时无适用班次，节点集合必为空
        HrAttDayRuleVo dayRule = context.getDayRule();
        if (dayRule == null || dayRule.getShift() == null) {
            return PunchNeed.stop(HrAttPunchStopReasonEnum.NO_SHIFT);
        }
        return PunchNeed.need();
    }

    /**
     * 判定是否为免打卡人员日。
     *
     * <p>免打卡人员不统计出勤：日结不生成日结果和节点，各计算链路统一使用本方法，
     * 不各自判断归属标记。人员资格失效、未归组不属于免打卡。</p>
     *
     * @param context 当日内核上下文
     * @return 归属标记为无需打卡时返回 true
     */
    public static boolean isNoAttendance(HrAttPunchDayContext context) {
        return resolve(context).getStopReason() == HrAttPunchStopReasonEnum.NEED_PUNCH_FALSE;
    }
}
