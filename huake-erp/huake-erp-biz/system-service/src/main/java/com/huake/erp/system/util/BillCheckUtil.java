package com.huake.erp.system.util;

import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 校验是否可以生成下游单据
 *
 * @author heyangyang
 * @since 2026-01-28
 */


public class BillCheckUtil {

    /**
     * 校验是否可以生成下游单据
     * 条件一：单据状态为执行中
     * 条件二：冻结中的不能生成
     * 条件三：单据状态是作废中、已作废的不能生成
     * 条件四：制单人为空不能生成
     * 条件五：启用审批流后，审核状态不是审核通过或空的不能生成
     *
     * @param billStatus        单据状态
     * @param orderFreezeStatus 单据冻结状态
     * @param preparedBy        单据创建人
     * @param flowStatus        单据流程状态
     * @return
     */
    public static boolean generateDownStreamBill(Integer billStatus, Boolean orderFreezeStatus, Long preparedBy, Integer flowStatus) {

        // 可以生成下游单据的状态是执行中
        if (!Objects.equals(billStatus, BizOrderStatusEnum.EXECUTE.getValue())) {
            return false;
        }

        // 非冻结中的可以生成下游单据
        if (orderFreezeStatus) {
            return false;
        }

        // 非系统创建的可以生成下游单据
        if (Objects.isNull(preparedBy) || Objects.equals(preparedBy, CommonConstants.SYSTEM_CREATE_BY)) {
            return false;
        }

        // 只有审批通过的才能生成下游单据
        List<Integer> approveFlowStateList = Arrays.asList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode());
        if (!approveFlowStateList.contains(flowStatus)) {
            return false;
        }
        return true;
    }
}


