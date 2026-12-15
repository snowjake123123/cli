package com.huake.erp.hr.service.attendance;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttPatch;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.resp.attendance.HrAttPatchRemainTimesRespVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 补卡次数口径服务。
 *
 * <p>次数周期固定为目标业务日期所在自然月（PRD 3.2.3），不按提交日期；占用口径为
 * 补卡节点有效占位（审批中预占＋已生效最终消耗），拒绝、撤回和取消成功后已释放不计入。
 * 考勤组未开启「限制补卡次数」时无次数概念，统一以 -1 表示不限制。</p>
 *
 * @author lwk
 * @since 2026-10-08
 */
@Service
@Slf4j
public class HrAttPatchQuotaService {

    /**
     * 无次数限制的剩余次数标识。
     */
    public static final int UNLIMITED = -1;

    @Resource
    private HrAttDayConfigService dayConfigService;

    @Resource
    private HrAttPatchReservationService patchReservationService;

    /**
     * 查询当前申请人在目标日期所在自然月的剩余补卡次数及考勤组补卡规则摘要。
     *
     * <p>对应补卡表单「本月剩余次数」字段：开启次数限制时返回剩余次数（下限 0），
     * 未开启时返回 -1（前端展示「不限制」）。未加入考勤组或考勤组未开启补卡时
     * 同样返回 -1，并附带 patchAllowFlag 供前端区分不可补场景。</p>
     *
     * @param targetDate 目标业务日期，同时决定考勤组规则与次数归属自然月；空时按当天
     * @return 剩余次数与考勤组补卡规则
     */
    public HrAttPatchRemainTimesRespVo remainTimes(Date targetDate) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long tenantId = simpleUser.getTenantId();
        Long orgId = simpleUser.getOrgId();
        Long userId = simpleUser.getUserId();
        Date businessDate = targetDate == null ? new Date() : targetDate;
        // 与节点校验、保存及提交共用目标日选版，历史优先使用日结果冻结版本。
        HrAttPunchDayContext context = dayConfigService.loadForApplication(orgId, userId, businessDate);
        HrAttGroup group = context.getGroup();
        HrAttPatchRemainTimesRespVo resp = new HrAttPatchRemainTimesRespVo();
        resp.setPatchAllowFlag(group == null ? 0 : group.getPatchAllowFlag());
        resp.setPatchTimesLimitFlag(group != null && Integer.valueOf(1).equals(group.getPatchTimesLimitFlag()) ? 1 : 0);
        resp.setPatchTimesPerMonth(group == null ? null : group.getPatchTimesPerMonth());
        resp.setPatchDayLimitFlag(group != null && Integer.valueOf(1).equals(group.getPatchDayLimitFlag()) ? 1 : 0);
        resp.setPatchLimitDays(group == null ? null : group.getPatchLimitDays());
        resp.setPatchType(group == null ? null : group.getPatchType());
        resp.setGroupVersionId(context.getGroupVersionId());
        resp.setRemainTimes(computeRemainTimes(group, tenantId, orgId, userId, businessDate, null));
        return resp;
    }

    /**
     * 计算指定人员在目标日期所在自然月的权威剩余补卡次数。
     *
     * @param group          考勤组，未归组时为空
     * @param tenantId       租户ID
     * @param orgId          组织ID
     * @param userId         组织用户ID
     * @param monthDate      目标业务日期，仅取其自然月
     * @param excludeApplyId 需排除占位的申请ID（重提交排除自身），可空
     * @return 剩余次数（开启限制时下限 0）；未开启限制或考勤组不可补时返回 -1
     */
    public int computeRemainTimes(HrAttGroup group, Long tenantId, Long orgId, Long userId,
                                  Date monthDate, Long excludeApplyId) {
        if (group == null || !Integer.valueOf(1).equals(group.getPatchAllowFlag())
                || !Integer.valueOf(1).equals(group.getPatchTimesLimitFlag())
                || group.getPatchTimesPerMonth() == null) {
            return UNLIMITED;
        }
        Date monthStart = DateUtil.beginOfMonth(DateUtil.beginOfDay(monthDate));
        Date monthEnd = DateUtil.endOfMonth(monthDate);
        int used = patchReservationService.countOccupiedByMonth(tenantId, orgId, userId, monthStart, monthEnd,
                excludeApplyId);
        return Math.max(0, group.getPatchTimesPerMonth() - used);
    }

    /**
     * 提交链路次数预检并固化剩余次数快照。
     *
     * <p>考勤组未开启补卡时阻断提交；开启次数限制且剩余为 0 时按 PRD「剩余 0 时
     * 禁止提交」阻断；通过后把服务端计算的剩余次数写入差异明细（无限制时置空，
     * 详情按口径展示「不限制」），不采信前端传入值。</p>
     *
     * @param apply  提交中的申请
     * @param patch  补卡差异明细（快照将被固化）
     * @param group  目标考勤组，由节点资格校验返回
     */
    public void prepareQuotaForSubmit(HrAttApply apply, HrAttPatch patch, HrAttGroup group) {
        if (group == null || !Integer.valueOf(1).equals(group.getPatchAllowFlag())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PATCH_RULE_INVALID);
        }
        int remainTimes = computeRemainTimes(group, apply.getTenantId(), apply.getOrgId(), apply.getUserId(),
                patch.getTargetDate(), apply.getId());
        if (remainTimes == 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_PATCH_QUOTA_EXHAUSTED);
        }
        patch.setRemainTimes(remainTimes < 0 ? null : remainTimes);
    }

}
