package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.wms.dao.WmsOtherInOrderMapper;
import com.huake.erp.wms.entity.WmsOtherInOrder;
import com.huake.erp.wms.entity.WmsOtherInProduct;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.service.wms.WmsOtherInEntryRemoteAdapterService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 其它入库单审核通过后的库存确认与完成回写服务。
 *
 * @author 杨海生
 * @since 2026-08-31
 */
@Service
@Slf4j
public class WmsAutoOtherInOrderService {
    @Resource
    private WmsOtherInOrderMapper wmsOtherInOrderMapper;
    @Resource
    private WmsOtherInProductService wmsOtherInProductService;
    @Resource
    private WmsOtherInEntryRemoteAdapterService wmsOtherInEntryRemoteAdapterService;

    /**
     * 其它入库审核通过业务：审核事务内登记确认 Saga（确认入库 -> ERP 完成回写），
     * 提交后再派发 WMS；无可入库产品行时不涉及库存动作，保持同步完成。
     *
     * @param formId 其它入库单 ID
     * @return 审核触发结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvedBusiness(Long formId) {
        WmsOtherInOrder order = wmsOtherInOrderMapper.selectOrder(formId);
        if (Objects.isNull(order)) {
            return PcsBizEventResult.fail(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        List<WmsOtherInProduct> products = wmsOtherInProductService.getProductListByOrderId(formId);
        if (wmsOtherInEntryRemoteAdapterService.registerConfirm(order, products)) {
            return PcsBizEventResult.success();
        }
        completeOrder(order);
        return PcsBizEventResult.success();
    }

    /**
     * 确认入库成功后的 ERP 完成链路：成本结转、实收仓位持久化、系统批次回写、
     * 入库单状态 CAS 推进。由其它入库完成 Saga 步骤调用，全部数据从库内重读，重试幂等。
     *
     * @param otherId 其它入库单 ID
     * @param action 冻结的确认动作类型
     * @param resultData 确认回执还原对象
     */
    @Transactional(rollbackFor = Exception.class)
    public void completeOtherInEntryAfterConfirm(Long otherId, WmsActionTypeEnum action, Object resultData) {
        WmsOtherInOrder order = wmsOtherInOrderMapper.selectOrder(otherId);
        if (Objects.isNull(order)) {
            throw new ServiceException(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        if (Objects.equals(order.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            log.info("其它入库已完成，完成步骤幂等跳过，otherId={}", otherId);
            return;
        }
        List<WmsOtherInProduct> products = wmsOtherInProductService.getProductListByOrderId(otherId);
        wmsOtherInEntryRemoteAdapterService.completeOtherInbound(order, products, action, resultData);
        completeOrder(order);
    }

    /**
     * 入库单状态 CAS 推进：执行中 -> 已完成；被并发撤回时条件更新失败转人工修复。
     *
     * @param order 其它入库单，包含审批流程配置快照
     */
    private void completeOrder(WmsOtherInOrder order) {
        Long otherId = order.getOtherId();
        // 完成步骤可能晚于提交事务执行，按流程配置恢复稳定审批状态，避免无审批单据显示为已审核。
        Integer stableFlowState = BizCommonCheckUtils.isEnableApproval(order.getInstanceId())
                ? PcsFlowStateEnum.AGREED.getCode() : PcsFlowStateEnum.EMPTY.getCode();
        int updated = wmsOtherInOrderMapper.update(null, new LambdaUpdateWrapper<WmsOtherInOrder>()
                .set(WmsOtherInOrder::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(WmsOtherInOrder::getFlowState, stableFlowState)
                .eq(WmsOtherInOrder::getOtherId, otherId)
                .eq(WmsOtherInOrder::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue()));
        if (updated != 1) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_STATUS_CHANGED, order.getBillCode());
        }
    }
}
