package com.huake.erp.business.util.check;

import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.workflow.service.PcsHiAssigneeService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Objects;
import java.util.Set;

import static com.huake.erp.model.base.constants.NumberConstants.LONG_ZERO;

/**
 * 业务单据通用校验规则
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-05-29
 */
@Component
public class BizCommonCheckUtils {

    @Resource
    private PcsHiAssigneeService pcsHiAssigneeService;

    private static final Set<Integer> INVALID_FLOW_STATES = Set.of(
            PcsFlowStateEnum.AGREED.getCode(),
            PcsFlowStateEnum.PENDING.getCode(),
            PcsFlowStateEnum.EMPTY.getCode());

    /**
     * 修改接口通用校验方法
     *
     * @param id 单据id
     * @param status 单据状态 BizOrderStatusEnum
     * @param instanceId 当前单据是否开启审批 0-没有开启审批
     * @param flowStatus 审批状态 PcsFlowStateEnum
     */
    public void editCheck(Long id, Integer status, Long instanceId, Integer flowStatus) {
        // 执行中的订单不允许修改
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(status)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_MODIFIED);
        }
        // 流程id不等于0代表开启审批，才校验审批规则
        if (Objects.nonNull(instanceId) && !LONG_ZERO.equals(instanceId)) {
            // 校验审批状态，已审批通过的单据不允许修改
            if (PcsFlowStateEnum.AGREED.getCode().equals(flowStatus)) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_APPROVAL_PASS_NOT_UPDATE);
            }
            // 多级审批节点下，只要第一级节点审批通过之后就不允许修改
            Boolean approved = pcsHiAssigneeService.checkWhetherFormApproved(id);
            if (PcsFlowStateEnum.PENDING.getCode().equals(flowStatus)
                    && Boolean.TRUE.equals(approved)) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_QUOTATION_APPROVED_PASS);
            }
        }
    }

    /**
     * 发起审批接口通用校验方法
     *
     * @param flowStatus 审批状态 PcsFlowStateEnum
     */
    public static void validateExistingRecordForApproval(Integer flowStatus) {
        // flowStatus为null时视为未提交状态，允许发起审批
        if (flowStatus != null && INVALID_FLOW_STATES.contains(flowStatus)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_SUBMIT);
        }
    }

    /**
     * 校验是否新增单据
     *
     * @param id 单据id
     * @return true-新增
     */
    public static boolean isNewOrder(Long id) {
        return Objects.isNull(id) || LONG_ZERO.equals(id);
    }

    /**
     * 校验是否开启审批
     *
     * @param instanceId 当前单据是否开启审批 0-没有开启审批
     * @return true-开启
     */
    public static boolean isEnableApproval(Long instanceId) {
        return Objects.nonNull(instanceId) && !NumberConstants.LONG_ZERO.equals(instanceId);
    }

    /**
     * 获取流程结束后业务表应保持的审核状态。
     *
     * @param instanceId 当前单据审批流程实例 ID，0 表示未开启审批
     * @return 启用审批返回已同意，未启用审批返回无审批
     */
    public static Integer stableApprovalStatus(Long instanceId) {
        return isEnableApproval(instanceId)
                ? PcsFlowStateEnum.AGREED.getCode() : PcsFlowStateEnum.EMPTY.getCode();
    }

}
