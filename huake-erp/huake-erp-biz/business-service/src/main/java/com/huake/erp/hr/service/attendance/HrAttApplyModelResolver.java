package com.huake.erp.hr.service.attendance;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.model.base.enums.PcsBillOperationScenarioEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.workflow.entity.PcsReModel;
import com.huake.erp.system.service.rule.SysRuleBillService;
import com.huake.erp.workflow.service.PcsReModelService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 考勤申请审批模型解析器：按申请类型和操作场景在服务端解析当前组织已部署的审批模型。
 *
 * <p>审批模型决定审批路由，不能采信客户端传值：传 -1 等非正数会让流程引擎走「无需审核」分支，
 * 传其他单据的模型会替换审批路由。调用方传入的模型 ID 必须命中服务端解析出的候选集合
 * （当前组织已部署、单据一致、场景一致），否则阻断；考勤申请不允许走「无需审批」。</p>
 *
 * @author sunxk
 * @since 2026-11-26
 */
@Service
public class HrAttApplyModelResolver {

    @Resource
    private SysRuleBillService sysRuleBillService;
    @Resource
    private PcsReModelService pcsReModelService;

    /**
     * 解析指定申请类型和操作场景下使用的审批模型。
     *
     * <p>考勤申请的提交、取消、修改都必须走审批流程，且流程必须由前端选择：
     * 当前组织未配置该场景的模型，或前端传入的模型不在候选集合内，都直接阻断，
     * 不回退到最新模型，也不沿用单据上原有的模型。</p>
     *
     * @param applyType        申请类型
     * @param scenario         操作场景
     * @param preferredModelId 前端选择的模型 ID；必须是该场景下的合法候选
     * @return 审批模型 ID
     */
    public Long resolve(HrAttApplyTypeEnum applyType, PcsBillOperationScenarioEnum scenario, Long preferredModelId) {
        List<Long> candidateIds = listCandidateIds(applyType, scenario);
        // 未配置该场景流程，或传入模型不在候选内，都直接阻断，不回退到其他模型
        if (candidateIds.isEmpty() || !candidateIds.contains(preferredModelId)) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_FLOW_NOT_CONFIGURED);
        }
        return preferredModelId;
    }

    /**
     * 查询指定申请类型和操作场景下当前组织已部署的审批模型，按模型 ID 去重且保持更新时间倒序。
     *
     * @param applyType 申请类型
     * @param scenario  操作场景
     * @return 候选模型 ID 集合；未配置时返回空集合
     */
    private List<Long> listCandidateIds(HrAttApplyTypeEnum applyType, PcsBillOperationScenarioEnum scenario) {
        SysRuleBill bill = sysRuleBillService.getByCodeEnum(ruleCode(applyType));
        if (bill == null || !JHLongUtil.isNotNullOrZero(bill.getMenuId())) {
            return Collections.emptyList();
        }
        // getModelIdByBill 已按当前组织的已部署实例过滤；菜单递归查询可能带出同一菜单下的其他单据，
        // 这里再按系统单据和操作场景精确收敛。
        List<PcsReModel> models = pcsReModelService.getModelIdByBill(bill.getMenuId(), scenario.getCode());
        if (models == null || models.isEmpty()) {
            return Collections.emptyList();
        }
        return models.stream()
                .filter(model -> Objects.equals(bill.getId(), model.getBillId())
                        && Objects.equals(scenario.getCode(), model.getBillOperationScenario())
                        && JHLongUtil.isNotNullOrZero(model.getId()))
                .map(PcsReModel::getId)
                .distinct()
                .toList();
    }

    /**
     * 获取申请类型对应的系统单据编码；提交、取消、修改场景的模型都配置在该单据上。
     *
     * @param applyType 申请类型
     * @return 系统单据编码
     */
    private SysRuleBillCodeEnum ruleCode(HrAttApplyTypeEnum applyType) {
        return switch (applyType) {
            case LEAVE -> SysRuleBillCodeEnum.ATTENDANCE_LEAVE_APPLY;
            case OUT -> SysRuleBillCodeEnum.ATTENDANCE_OUT_APPLY;
            case TRAVEL -> SysRuleBillCodeEnum.ATTENDANCE_TRAVEL_APPLY;
            case OVERTIME -> SysRuleBillCodeEnum.ATTENDANCE_OVERTIME_APPLY;
            case PATCH -> SysRuleBillCodeEnum.ATTENDANCE_PATCH_APPLY;
        };
    }
}
